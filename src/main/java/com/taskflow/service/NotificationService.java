package com.taskflow.service;
import com.taskflow.config.AppSettings;
import com.taskflow.dao.JdbcDao;
import javafx.application.Platform;
import org.controlsfx.control.Notifications;
import java.time.LocalDateTime;
import java.util.concurrent.*;
public final class NotificationService implements AutoCloseable {
    private final ScheduledExecutorService executor=Executors.newSingleThreadScheduledExecutor(r->{ Thread t=new Thread(r,"taskflow-reminders"); t.setDaemon(true); return t; });
    public NotificationService(JdbcDao db,AuthService auth,AppSettings settings) {
        executor.scheduleWithFixedDelay(()->{
            try {
                if(!settings.notifications()) return;
                long uid=auth.user().id();
                var rows=db.query("SELECT t.id,t.title FROM tasks t JOIN projects p ON p.id=t.project_id JOIN project_members m ON m.project_id=t.project_id WHERE m.user_id=? AND p.is_archived=FALSE AND t.completed_at IS NULL AND t.notified=FALSE AND t.deadline BETWEEN ? AND ? AND (t.assignee_id=? OR (t.assignee_id IS NULL AND t.created_by=?))",uid,LocalDateTime.now(),LocalDateTime.now().plusHours(settings.reminderHours()),uid,uid);
                for(var row:rows) {
                    long id=JdbcDao.number(row,"id");
                    if(db.update("UPDATE tasks SET notified=TRUE WHERE id=? AND notified=FALSE",id)==1)
                        Platform.runLater(()->Notifications.create().title("TaskFlow · Sắp đến hạn").text(JdbcDao.string(row,"title")).showInformation());
                }
            } catch(Exception e) { org.slf4j.LoggerFactory.getLogger(getClass()).warn("Không thể kiểm tra nhắc việc",e); }
        },15,300,TimeUnit.SECONDS);
    }
    @Override public void close() { executor.shutdownNow(); }
}
