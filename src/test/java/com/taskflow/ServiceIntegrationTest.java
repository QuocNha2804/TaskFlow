package com.taskflow;

import com.taskflow.config.AppSettings;
import com.taskflow.dao.JdbcDao;
import com.taskflow.exception.AppException;
import com.taskflow.model.*;
import com.taskflow.model.enums.Priority;
import com.taskflow.service.*;
import com.taskflow.util.*;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.prefs.Preferences;
import static org.junit.jupiter.api.Assertions.*;

class ServiceIntegrationTest {
    JdbcDao db;AuthService auth;ProjectService projects;TaskService tasks;ExportService exports;AppSettings settings;
    Preferences preferences; long pid;long todo;long done;long uid;
    @TempDir Path temp;
    @BeforeEach void setup() throws Exception {
        JdbcDataSource source=new JdbcDataSource();source.setURL("jdbc:h2:mem:"+UUID.randomUUID()+";MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");
        db=new JdbcDao(source);
        String schema=Files.readString(Path.of("src/main/resources/db/schema.sql"));
        schema=schema.substring(schema.indexOf("CREATE TABLE"));
        schema=schema.replaceAll("(?m)^\\s*INDEX idx_[^\\n]+\\n","").replaceAll(",\\s*\\)","\n)");
        for(String sql:schema.split(";")) if(!sql.isBlank()) db.update(sql);
        preferences=Preferences.userRoot().node("com/taskflow-tests/"+UUID.randomUUID());settings=new AppSettings(preferences);
        auth=new AuthService(db,settings);projects=new ProjectService(db,auth);tasks=new TaskService(db,auth,projects);exports=new ExportService(db,projects,tasks,auth);
        auth.register("owner","owner@example.com","Owner","Password123!");auth.login("owner","Password123!",false);uid=auth.user().id();
        pid=projects.save(null,"Test project","Description","#6366f1","folder",null,null,false);
        todo=projects.columns(pid).getFirst().id();done=projects.columns(pid).getLast().id();
    }
    @AfterEach void cleanup() throws Exception { preferences.removeNode(); }
    long task(String title){return tasks.save(null,pid,todo,title,"",Priority.HIGH,LocalDateTime.now().plusHours(4),uid,"design, java");}
    @Test void passwordsAndRememberTokenAreSafe(){
        assertNotEquals("Password123!",db.query("SELECT password_hash FROM users").getFirst().get("password_hash"));
        assertThrows(AppException.class,()->auth.login("owner","wrong",false));
        auth.login("owner","Password123!",true);String token=settings.token();assertFalse(token.isBlank());
        assertNotEquals(token,db.query("SELECT token_hash FROM user_sessions").getFirst().get("token_hash"));
        AuthService restored=new AuthService(db,settings);assertTrue(restored.restore());assertEquals(uid,restored.user().id());
        auth.password("Password123!","NewPassword123!");assertEquals(0,db.query("SELECT * FROM user_sessions").size());
        settings.token(token);assertFalse(new AuthService(db,settings).restore());
    }
    @Test void moveReordersAndMaintainsCompletion(){
        long first=task("First"),second=task("Second"),third=task("Third");tasks.move(third,todo,0);
        assertEquals(List.of(third,first,second),tasks.project(pid).stream().map(Task::id).toList());
        tasks.move(first,done,0);assertNotNull(tasks.get(first).completedAt());
        assertEquals(List.of(0,1),tasks.project(pid).stream().filter(t->t.columnId()==todo).map(Task::position).toList());
        var completed=tasks.get(first).completedAt();tasks.move(first,done,0);assertEquals(completed,tasks.get(first).completedAt());
        tasks.move(first,todo,0);assertNull(tasks.get(first).completedAt());
    }
    @Test void rejectsCrossProjectColumnAndUnauthorizedAccess(){
        long id=task("Private");long other=projects.save(null,"Other","","#6366f1","folder",null,null,false);
        assertThrows(AppException.class,()->tasks.move(id,projects.columns(other).getFirst().id(),0));
        auth.register("outsider","other@example.com","Other","Password123!");auth.login("outsider","Password123!",false);
        assertTrue(projects.list().isEmpty());assertThrows(AppException.class,()->tasks.get(id));assertThrows(AppException.class,()->projects.delete(pid));
    }
    @Test void onlyOwnerCanManageMembersAndAssigneeMustBeMember(){
        long id=task("Task");auth.register("member","member@example.com","Member","Password123!");projects.addMember(pid,"member");
        long member=projects.members(pid).stream().filter(u->u.username().equals("member")).findFirst().orElseThrow().id();
        tasks.save(id,pid,todo,"Task","",Priority.LOW,null,member,"");projects.removeMember(pid,member);assertNull(tasks.get(id).assigneeId());
        assertThrows(AppException.class,()->tasks.save(id,pid,todo,"Task","",Priority.LOW,null,member,""));
        projects.addMember(pid,"member");auth.login("member","Password123!",false);assertThrows(AppException.class,()->projects.addMember(pid,"owner"));assertThrows(AppException.class,()->projects.column(null,pid,"Bad",0,false));
    }
    @Test void saveRollsBackWhenTagValidationFails(){
        long id=task("Original");assertThrows(AppException.class,()->tasks.save(id,pid,todo,"Changed","",Priority.LOW,null,null,"x".repeat(51)));
        assertEquals("Original",tasks.get(id).title());assertEquals("design, java",tasks.get(id).tags());
    }
    @Test void archivePreventsTaskMutationAndDeleteCascades(){
        long id=task("Archive");tasks.subtask(id,null,"Check",false);tasks.comment(id,"Comment");
        projects.save(pid,"Test project","","#6366f1","folder",null,null,true);assertThrows(AppException.class,()->tasks.delete(id));
        projects.delete(pid);for(String table:List.of("tasks","subtasks","comments","tags","task_tags","activity_logs","board_columns","project_members"))assertTrue(db.query("SELECT * FROM "+table).isEmpty(),table);
    }
    @Test void backupRoundTripAndMalformedImportRollBack() throws Exception {
        long id=task("Backup");tasks.subtask(id,null,"Completed checklist",true);tasks.comment(id,"Example comment");tasks.move(id,done,0);
        Path file=temp.resolve("backup.json");exports.exportJson(file);String json=Files.readString(file);assertFalse(json.contains("password_hash"));assertFalse(json.contains("token_hash"));
        assertEquals(1,exports.importJson(file));assertEquals(2,projects.list().size());
        Task copy=tasks.list().stream().filter(t->t.projectId()!=pid).findFirst().orElseThrow();assertEquals("Backup",copy.title());assertEquals(1,copy.subtaskDone());assertEquals(1,copy.commentCount());assertEquals("design, java",copy.tags());assertNotNull(copy.completedAt());
        Files.writeString(file,json.replace("\"priority\": \"HIGH\"","\"priority\": \"INVALID\""));assertThrows(AppException.class,()->exports.importJson(file));assertEquals(2,projects.list().size());
    }
    @Test void columnCompletionFlagRecomputesTasks(){long id=task("Task");projects.column(todo,pid,"Completed",2,true);assertNotNull(tasks.get(id).completedAt());projects.column(todo,pid,"Reopened",0,false);assertNull(tasks.get(id).completedAt());assertThrows(AppException.class,()->projects.deleteColumn(pid,todo));}
    @Test void csvEscapesFormulasAndQuotes() throws Exception {long id=task("=SUM(1,2)\" test");Path file=temp.resolve("tasks.csv");CsvUtil.write(file,List.of(tasks.get(id)));String csv=Files.readString(file);assertTrue(csv.startsWith("\uFEFF"));assertTrue(csv.contains("\"'=SUM(1,2)\"\" test\""));}
    @Test void deadlineEditClearsReminderFlag(){long id=task("Reminder");db.update("UPDATE tasks SET notified=TRUE WHERE id=?",id);Task t=tasks.get(id);tasks.save(id,pid,todo,t.title(),"",t.priority(),t.deadline(),uid,t.tags());assertTrue(JdbcDao.bool(db.query("SELECT notified FROM tasks WHERE id=?",id).getFirst(),"notified"));tasks.save(id,pid,todo,t.title(),"",t.priority(),t.deadline().plusHours(1),uid,t.tags());assertFalse(JdbcDao.bool(db.query("SELECT notified FROM tasks WHERE id=?",id).getFirst(),"notified"));}
}
