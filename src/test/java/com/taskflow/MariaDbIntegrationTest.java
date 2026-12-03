package com.taskflow;

import com.taskflow.config.AppSettings;
import com.taskflow.dao.JdbcDao;
import com.taskflow.model.enums.Priority;
import com.taskflow.service.*;
import com.zaxxer.hikari.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.prefs.Preferences;
import static org.junit.jupiter.api.Assertions.*;

/** Optional real MariaDB test. Point only at a disposable DB initialized from schema.sql + seed.sql. */
@EnabledIfSystemProperty(named="taskflow.test.mariadb.url",matches=".+")
class MariaDbIntegrationTest {
    @TempDir Path temp;
    private static final class Rollback extends RuntimeException {}
    @Test void seedAndFullWorkflowOnMariaDb() throws Exception {
        HikariConfig config=new HikariConfig();config.setJdbcUrl(System.getProperty("taskflow.test.mariadb.url"));config.setUsername(System.getProperty("taskflow.test.mariadb.user","root"));config.setPassword(System.getProperty("taskflow.test.mariadb.password",""));
        Preferences prefs=Preferences.userRoot().node("com/taskflow-tests/"+UUID.randomUUID());
        try(HikariDataSource pool=new HikariDataSource(config)) {
            JdbcDao db=new JdbcDao(pool);AuthService auth=new AuthService(db,new AppSettings(prefs));ProjectService projects=new ProjectService(db,auth);TaskService tasks=new TaskService(db,auth,projects);ExportService exports=new ExportService(db,projects,tasks,auth);
            auth.login("demo","TaskFlow@123",false);assertEquals(2,projects.list().size());assertEquals(15,tasks.list().size());
            assertThrows(Rollback.class,()->db.transaction(()->{
                long pid=projects.save(null,"MariaDB integration","","#6366f1","folder",null,null,false);
                var columns=projects.columns(pid);long todo=columns.getFirst().id(),done=columns.getLast().id();
                long task=tasks.save(null,pid,todo,"Kiểm tra MariaDB","UTF-8: Tiếng Việt",Priority.URGENT,LocalDateTime.now().plusHours(1),auth.user().id(),"java, test");
                tasks.subtask(task,null,"Checklist",true);tasks.comment(task,"Comment");tasks.move(task,done,0);assertNotNull(tasks.get(task).completedAt());assertEquals(1,tasks.get(task).subtaskDone());
                tasks.save(task,pid,todo,"Updated","",Priority.LOW,null,null,"new-tag");assertNull(tasks.get(task).completedAt());assertEquals("new-tag",tasks.get(task).tags());
                projects.column(null,pid,"Review",3,false);
                Path backup=temp.resolve("mariadb.json");exports.exportJson(backup);assertEquals(3,exports.importJson(backup));assertEquals(6,projects.list().size());
                throw new Rollback();
            }));
            assertEquals(2,projects.list().size());assertEquals(15,tasks.list().size());
        } finally {prefs.removeNode();}
    }
}
