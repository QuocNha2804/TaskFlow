package com.taskflow.service;
import com.taskflow.dao.JdbcDao;
import com.taskflow.model.*;
import com.taskflow.exception.*;
import com.taskflow.util.Validator;
import java.time.LocalDate;
import java.util.*;

public final class ProjectService {
    private final JdbcDao db; private final AuthService auth;
    public ProjectService(JdbcDao db,AuthService auth) { this.db=db; this.auth=auth; }
    public List<Project> list() { return db.query("SELECT p.* FROM projects p JOIN project_members m ON m.project_id=p.id WHERE m.user_id=? ORDER BY p.is_archived,p.id",auth.user().id()).stream().map(Project::from).toList(); }
    public Project require(long id) { return list().stream().filter(p->p.id()==id).findFirst().orElseThrow(()->new AppException("Bạn không có quyền truy cập project này.")); }
    public void owner(long id) { if(require(id).ownerId()!=auth.user().id()) throw new AppException("Chỉ Owner được quản lý project và thành viên."); }
    public long save(Long id,String name,String description,String color,String icon,LocalDate start,LocalDate end,boolean archived) {
        String validName=Validator.required(name,"Tên project",150);
        if(start!=null&&end!=null&&end.isBefore(start)) throw new ValidationException("Ngày kết thúc phải sau ngày bắt đầu.");
        return db.transaction(()->{
            if(id!=null) { owner(id); db.update("UPDATE projects SET name=?,description=?,color=?,icon=?,start_date=?,end_date=?,is_archived=? WHERE id=?",validName,description,color,icon,start,end,archived,id); return id; }
            long key=db.insert("INSERT INTO projects(name,description,color,icon,start_date,end_date,owner_id) VALUES(?,?,?,?,?,?,?)",validName,description,color,icon,start,end,auth.user().id());
            db.update("INSERT INTO project_members(project_id,user_id,role) VALUES(?,?,'OWNER')",key,auth.user().id());
            String[] names={"To Do","In Progress","Done"};
            for(int i=0;i<3;i++) db.insert("INSERT INTO board_columns(project_id,name,position,is_done_column) VALUES(?,?,?,?)",key,names[i],i,i==2);
            return key;
        });
    }
    public void delete(long id) { owner(id); db.update("DELETE FROM projects WHERE id=?",id); }
    public List<User> members(long id) { require(id); return db.query("SELECT u.* FROM users u JOIN project_members m ON m.user_id=u.id WHERE m.project_id=? ORDER BY m.role DESC,u.full_name",id).stream().map(User::from).toList(); }
    public void addMember(long id,String username) {
        owner(id); var rows=db.query("SELECT id FROM users WHERE username=?",username.strip());
        if(rows.isEmpty()) throw new ValidationException("Không tìm thấy tài khoản. Thành viên cần đăng ký trước.");
        long uid=JdbcDao.number(rows.getFirst(),"id");
        if(!db.query("SELECT user_id FROM project_members WHERE project_id=? AND user_id=?",id,uid).isEmpty()) throw new ValidationException("Tài khoản đã là thành viên.");
        db.update("INSERT INTO project_members(project_id,user_id,role) VALUES(?,?,'MEMBER')",id,uid);
    }
    public void removeMember(long id,long uid) {
        owner(id); if(require(id).ownerId()==uid) throw new ValidationException("Không thể xóa Owner.");
        db.transaction(()->{ db.update("UPDATE tasks SET assignee_id=NULL WHERE project_id=? AND assignee_id=?",id,uid); db.update("DELETE FROM project_members WHERE project_id=? AND user_id=?",id,uid); return null; });
    }
    public List<BoardColumn> columns(long pid) { require(pid); return db.query("SELECT * FROM board_columns WHERE project_id=? ORDER BY position,id",pid).stream().map(BoardColumn::from).toList(); }
    public long column(Long id,long pid,String name,int wip,boolean done) {
        owner(pid); String valid=Validator.required(name,"Tên cột",100);
        if(wip<0) throw new ValidationException("WIP limit phải >= 0.");
        if(id==null) return db.insert("INSERT INTO board_columns(project_id,name,position,wip_limit,is_done_column) VALUES(?,?,(SELECT COALESCE(MAX(c.position),-1)+1 FROM board_columns c WHERE c.project_id=?),?,?)",pid,valid,pid,wip,done);
        return db.transaction(()->{
            db.update("UPDATE board_columns SET name=?,wip_limit=?,is_done_column=? WHERE id=? AND project_id=?",valid,wip,done,id,pid);
            db.update("UPDATE tasks SET completed_at=CASE WHEN ? THEN COALESCE(completed_at,CURRENT_TIMESTAMP) ELSE NULL END,updated_at=CURRENT_TIMESTAMP WHERE column_id=? AND project_id=?",done,id,pid);
            return id;
        });
    }
    public void deleteColumn(long pid,long id) {
        owner(pid);
        if(columns(pid).size()<=1) throw new ValidationException("Project cần ít nhất một cột.");
        if(!db.query("SELECT id FROM tasks WHERE column_id=?",id).isEmpty()) throw new ValidationException("Hãy chuyển hết task trước khi xóa cột.");
        db.update("DELETE FROM board_columns WHERE id=? AND project_id=?",id,pid);
    }
}
