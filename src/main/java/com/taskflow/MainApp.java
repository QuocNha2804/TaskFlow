package com.taskflow;

import com.taskflow.config.*;
import com.taskflow.dao.JdbcDao;
import com.taskflow.service.*;
import com.taskflow.ui.*;
import com.zaxxer.hikari.HikariDataSource;
import javafx.application.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.concurrent.Task;

public final class MainApp extends Application {
    public static MainApp app;
    public final AppSettings settings=new AppSettings();
    public AuthService auth; public ProjectService projects; public TaskService tasks;
    public ExportService exports; public final AnalyticsService analytics=new AnalyticsService();
    public Stage stage; public ViewManager views;
    private HikariDataSource pool; private NotificationService reminders;
    @Override public void start(Stage stage) {
        app=this; this.stage=stage; stage.setTitle("TaskFlow · Quản lý công việc");
        stage.setMinWidth(1050); stage.setMinHeight(700);
        Scene scene=new Scene(new StackPane(new Label("Đang kết nối TaskFlow…")),1360,850);
        ThemeManager.apply(scene,settings.dark()); stage.setScene(scene); stage.show();
        Task<Void> startup=new Task<>() { @Override protected Void call() {
            pool=DatabaseConfig.open(); JdbcDao db=new JdbcDao(pool);
            auth=new AuthService(db,settings); projects=new ProjectService(db,auth); tasks=new TaskService(db,auth,projects);
            exports=new ExportService(db,projects,tasks,auth); auth.restore();
            return null;
        }};
        startup.setOnSucceeded(e->{ views=new ViewManager(stage); try { auth.user(); showMain(); } catch(com.taskflow.exception.AppException ex) { views.show("auth/login"); } });
        startup.setOnFailed(e->{ org.slf4j.LoggerFactory.getLogger(getClass()).error("Khởi động thất bại",startup.getException());
            Label message=new Label("Không thể kết nối MariaDB.\n\n1. Chạy db/schema.sql rồi db/seed.sql.\n2. Tạo db.properties theo README.\n3. Kiểm tra MariaDB và khởi động lại ứng dụng.\n\n"+startup.getException().getMessage()); message.setWrapText(true); scene.setRoot(new StackPane(message)); });
        Thread thread=new Thread(startup,"taskflow-startup"); thread.setDaemon(true); thread.start();
    }
    public void showMain() { views.show("layout/main_layout"); if(reminders!=null) reminders.close(); reminders=new NotificationService(new JdbcDao(pool),auth,settings); }
    public void logout() { if(reminders!=null) reminders.close(); auth.logout(); views.show("auth/login"); }
    @Override public void stop() { if(reminders!=null) reminders.close(); if(pool!=null) pool.close(); }
}
