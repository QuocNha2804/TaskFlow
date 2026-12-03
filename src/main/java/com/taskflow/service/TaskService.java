package com.taskflow.service;

import com.taskflow.dao.JdbcDao;
import com.taskflow.model.*;
import com.taskflow.model.enums.Priority;
import com.taskflow.util.Validator;
import com.taskflow.exception.*;
import java.time.LocalDateTime;
import java.util.*;

public final class TaskService {
    private final JdbcDao db; private final AuthService auth; private final ProjectService projects;
    public TaskService(JdbcDao db,AuthService auth,ProjectService projects) { this.db=db; this.auth=auth; this.projects=projects; }
    private static final String SELECT="""
        SELECT t.*,p.name project_name,c.name column_name,u.full_name assignee_name,u.avatar_color assignee_color,u.avatar_url assignee_avatar_url,
        (SELECT GROUP_CONCAT(g.name ORDER BY g.name SEPARATOR ', ') FROM task_tags tt JOIN tags g ON g.id=tt.tag_id WHERE tt.task_id=t.id) tags,
        (SELECT COUNT(*) FROM subtasks s WHERE s.task_id=t.id) subtask_count,
        (SELECT COUNT(*) FROM subtasks s WHERE s.task_id=t.id AND s.is_completed=TRUE) subtask_done,
        (SELECT COUNT(*) FROM comments cm WHERE cm.task_id=t.id) comment_count
        FROM tasks t JOIN projects p ON p.id=t.project_id JOIN board_columns c ON c.id=t.column_id
        LEFT JOIN users u ON u.id=t.assignee_id JOIN project_members m ON m.project_id=p.id
        WHERE m.user_id=?
        """;
    public List<Task> list() { return db.query(SELECT+" ORDER BY t.position,t.id",auth.user().id()).stream().map(Task::from).toList(); }
    public Task get(long id) { var rows=db.query(SELECT+" AND t.id=?",auth.user().id(),id); if(rows.isEmpty()) throw new AppException("Task không tồn tại hoặc bạn không có quyền."); return Task.from(rows.getFirst()); }
    public List<Task> project(long pid) { projects.require(pid); return list().stream().filter(t->t.projectId()==pid).toList(); }
    private void editable(long pid) { if(projects.require(pid).archived()) throw new ValidationException("Project đã lưu trữ. Owner cần kích hoạt lại để chỉnh sửa."); }
    public long save(Long id,long pid,long column,String title,String description,Priority priority,LocalDateTime deadline,Long assignee,String tags) {
        editable(pid); String valid=Validator.required(title,"Tiêu đề task",250);
        if(priority==null) throw new ValidationException("Chọn độ ưu tiên.");
        BoardColumn target=projects.columns(pid).stream().filter(c->c.id()==column).findFirst().orElseThrow(()->new ValidationException("Cột không thuộc project."));
        if(assignee!=null&&projects.members(pid).stream().noneMatch(u->u.id()==assignee)) throw new ValidationException("Người được giao phải là thành viên project.");
        return db.transaction(()->{
            db.query("SELECT id FROM projects WHERE id=? FOR UPDATE",pid);
            Task old=id==null?null:get(id);
            if(old!=null&&old.projectId()!=pid) throw new ValidationException("Không thể đổi project của task.");
            LocalDateTime completed=target.done()?(old!=null&&old.completedAt()!=null?old.completedAt():LocalDateTime.now()):null;
            long key;
            if(old==null) {
                key=db.insert("INSERT INTO tasks(project_id,column_id,title,description,priority,position,deadline,assignee_id,created_by,completed_at) VALUES(?,?,?,?,?,?,?,?,?,?)",pid,column,valid,description,priority,nextPosition(column),deadline,assignee,auth.user().id(),completed);
                log(key,"Tạo task");
            } else {
                db.update("UPDATE tasks SET column_id=?,title=?,description=?,priority=?,position=?,deadline=?,assignee_id=?,completed_at=?,notified=CASE WHEN ? THEN notified ELSE FALSE END,updated_at=CURRENT_TIMESTAMP WHERE id=?",column,valid,description,priority,old.columnId()==column?old.position():nextPosition(column),deadline,assignee,completed,Objects.equals(old.deadline(),deadline),id);
                key=id;
                if(old.columnId()!=column) normalizeColumn(old.columnId());
                if(old.columnId()!=column) log(key,"Đổi trạng thái: "+old.columnName()+" → "+target.name());
                if(!Objects.equals(old.deadline(),deadline)) log(key,"Đổi deadline: "+deadline);
                if(!Objects.equals(old.assigneeId(),assignee)) log(key,"Giao việc: "+(assignee==null?"Chưa giao":projects.members(pid).stream().filter(u->u.id()==assignee).findFirst().orElseThrow().fullName()));
                log(key,"Cập nhật task");
            }
            db.update("DELETE FROM task_tags WHERE task_id=?",key);
            if(tags!=null) for(String raw:tags.split(",")) {
                if(raw.isBlank()) continue;
                String tag=Validator.required(raw,"Tag",50);
                var existing=db.query("SELECT id FROM tags WHERE project_id=? AND name=?",pid,tag);
                long tagId=existing.isEmpty()?db.insert("INSERT INTO tags(project_id,name) VALUES(?,?)",pid,tag):JdbcDao.number(existing.getFirst(),"id");
                if(db.query("SELECT task_id FROM task_tags WHERE task_id=? AND tag_id=?",key,tagId).isEmpty()) db.update("INSERT INTO task_tags(task_id,tag_id) VALUES(?,?)",key,tagId);
            }
            return key;
        });
    }
    private int nextPosition(long column) { return (int)JdbcDao.number(db.query("SELECT COALESCE(MAX(position),-1)+1 n FROM tasks WHERE column_id=?",column).getFirst(),"n"); }
    private void normalizeColumn(long column) {
        var order=db.query("SELECT id FROM tasks WHERE column_id=? ORDER BY position,id",column);
        for(int i=0;i<order.size();i++) db.update("UPDATE tasks SET position=? WHERE id=?",i,JdbcDao.number(order.get(i),"id"));
    }
    public void move(long id,long targetColumn,int index) {
        db.transaction(()->{
            Task task=get(id); editable(task.projectId());
            db.query("SELECT id FROM projects WHERE id=? FOR UPDATE",task.projectId());
            BoardColumn target=projects.columns(task.projectId()).stream().filter(c->c.id()==targetColumn).findFirst().orElseThrow(()->new ValidationException("Cột không hợp lệ."));
            List<Long> order=new ArrayList<>(db.query("SELECT id FROM tasks WHERE column_id=? ORDER BY position,id",targetColumn).stream().map(r->JdbcDao.number(r,"id")).filter(k->k!=id).toList());
            order.add(Math.max(0,Math.min(index,order.size())),id);
            db.update("UPDATE tasks SET column_id=?,completed_at=?,updated_at=CURRENT_TIMESTAMP WHERE id=?",targetColumn,target.done()?(task.completedAt()==null?LocalDateTime.now():task.completedAt()):null,id);
            for(int i=0;i<order.size();i++) db.update("UPDATE tasks SET position=? WHERE id=?",i,order.get(i));
            if(task.columnId()!=targetColumn) normalizeColumn(task.columnId());
            if(task.columnId()!=targetColumn) log(id,"Đổi trạng thái: "+task.columnName()+" → "+target.name());
            return null;
        });
    }
    public void priority(long id,Priority p) { Task t=get(id); editable(t.projectId()); db.transaction(()->{ db.update("UPDATE tasks SET priority=?,updated_at=CURRENT_TIMESTAMP WHERE id=?",p,id); log(id,"Độ ưu tiên: "+p); return null; }); }
    public void delete(long id) { db.transaction(()->{Task t=get(id);editable(t.projectId());db.query("SELECT id FROM projects WHERE id=? FOR UPDATE",t.projectId());db.update("DELETE FROM tasks WHERE id=?",id);normalizeColumn(t.columnId());return null;}); }
    public void log(long id,String action) { db.insert("INSERT INTO activity_logs(task_id,user_id,action) VALUES(?,?,?)",id,auth.user().id(),action); }
    public List<Map<String,Object>> subtasks(long id) { get(id); return db.query("SELECT * FROM subtasks WHERE task_id=? ORDER BY position,id",id); }
    public void subtask(long task,Long id,String title,boolean completed) {
        editable(get(task).projectId()); String valid=Validator.required(title,"Checklist",250);
        db.transaction(()->{ if(id==null) db.insert("INSERT INTO subtasks(task_id,title,is_completed,position) VALUES(?,?,?,(SELECT COUNT(*) FROM subtasks s WHERE s.task_id=?))",task,valid,completed,task);
            else db.update("UPDATE subtasks SET title=?,is_completed=? WHERE id=? AND task_id=?",valid,completed,id,task);
            log(task,"Cập nhật checklist"); return null; });
    }
    public void deleteSubtask(long task,long id) { editable(get(task).projectId()); db.update("DELETE FROM subtasks WHERE id=? AND task_id=?",id,task); }
    public List<Map<String,Object>> comments(long id) { get(id); return db.query("SELECT c.*,u.full_name FROM comments c JOIN users u ON u.id=c.user_id WHERE task_id=? ORDER BY created_at,id",id); }
    public void comment(long id,String text) { editable(get(id).projectId()); db.insert("INSERT INTO comments(task_id,user_id,content) VALUES(?,?,?)",id,auth.user().id(),Validator.required(text,"Bình luận",5000)); }
    public void deleteComment(long task,long id) {
        Task t=get(task); editable(t.projectId());
        if(projects.require(t.projectId()).ownerId()==auth.user().id()) db.update("DELETE FROM comments WHERE task_id=? AND id=?",task,id);
        else db.update("DELETE FROM comments WHERE task_id=? AND id=? AND user_id=?",task,id,auth.user().id());
    }
    public List<Map<String,Object>> activity(long id) { get(id); return db.query("SELECT a.*,u.full_name FROM activity_logs a LEFT JOIN users u ON u.id=a.user_id WHERE task_id=? ORDER BY created_at DESC,id DESC",id); }
    public List<Map<String,Object>> recent() { return db.query("SELECT a.*,u.full_name,t.title FROM activity_logs a JOIN tasks t ON t.id=a.task_id JOIN project_members m ON m.project_id=t.project_id LEFT JOIN users u ON u.id=a.user_id WHERE m.user_id=? ORDER BY a.created_at DESC,a.id DESC LIMIT 20",auth.user().id()); }
}
