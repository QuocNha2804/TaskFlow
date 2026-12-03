package com.taskflow;

import com.taskflow.controller.MainLayoutController;
import com.taskflow.ui.*;
import javafx.application.Platform;
import javafx.scene.*;
import javafx.stage.Stage;
import javafx.scene.image.WritableImage;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

/** Loads real FXML/controllers with populated services on the JavaFX thread. Requires a desktop. */
@EnabledOnOs(OS.WINDOWS)
class JavaFxViewTest {
    private ServiceIntegrationTest fixture;
    @org.junit.jupiter.api.io.TempDir Path temp;
    @BeforeEach void setup() throws Exception { fixture=new ServiceIntegrationTest(); fixture.temp=temp; fixture.setup(); }
    @AfterEach void cleanup() throws Exception { if(fixture.preferences!=null) fixture.cleanup(); }
    @BeforeAll static void startToolkit() throws Exception {
        CountDownLatch latch=new CountDownLatch(1);
        Platform.startup(()->{Platform.setImplicitExit(false);latch.countDown();});
        assertTrue(latch.await(15,TimeUnit.SECONDS));
    }
    @Test void allViewsLoadInLightAndDark() throws Exception {
        fixture.projects.save(fixture.pid,"TaskFlow Desktop","Lập kế hoạch rõ ràng · Hoàn thành từng việc nhỏ","#6366f1","◈",null,null,false);
        fixture.task("Hoàn thiện tài liệu hướng dẫn");
        long moving=fixture.task("Xây dựng Kanban kéo thả");fixture.tasks.move(moving,fixture.projects.columns(fixture.pid).get(1).id(),0);
        fixture.tasks.subtask(moving,null,"Hiển thị các cột",true);fixture.tasks.subtask(moving,null,"Cập nhật thứ tự",false);fixture.tasks.comment(moving,"Kiểm tra kéo thả và deadline.");
        long completed=fixture.task("Thiết kế database MariaDB");fixture.tasks.move(completed,fixture.done,0);
        FutureTask<Void> check=new FutureTask<>(()->{
            MainApp app=new MainApp();MainApp.app=app;app.auth=fixture.auth;app.projects=fixture.projects;app.tasks=fixture.tasks;app.exports=fixture.exports;
            Stage stage=new Stage();app.stage=stage;stage.setScene(new Scene(new javafx.scene.layout.StackPane(),1360,850));app.views=new ViewManager(stage);
            try {
                for(boolean dark:new boolean[]{false,true}) {
                    ThemeManager.apply(stage.getScene(),dark);
                    stage.getScene().setRoot(ViewManager.load("auth/login"));
                    stage.getScene().setRoot(ViewManager.load("layout/main_layout"));stage.show();
                    MainLayoutController.current.selectedProject=fixture.pid;
                    for(String view:new String[]{"dashboard","board","calendar","task_table","analytics","settings"}) {
                        MainLayoutController.current.navigate(view);stage.getScene().getRoot().applyCss();stage.getScene().getRoot().layout();
                        if(view.equals("board")) {
                            for(var node:stage.getScene().getRoot().lookupAll(".page-title")) { if(node.getParent()!=null) node.getParent().setOpacity(1); }
                            stage.getScene().getRoot().lookupAll(".kanban-column").forEach(node->{javafx.scene.Node ancestor=node;while(ancestor!=null){ancestor.setOpacity(1);ancestor=ancestor.getParent();}});
                            WritableImage image=stage.getScene().snapshot(null);
                            BufferedImage png=new BufferedImage((int)image.getWidth(),(int)image.getHeight(),BufferedImage.TYPE_INT_ARGB);
                            for(int y=0;y<png.getHeight();y++)for(int x=0;x<png.getWidth();x++)png.setRGB(x,y,image.getPixelReader().getArgb(x,y));
                            Path path=Path.of("target","screenshots",dark?"board-dark.png":"board-light.png");Files.createDirectories(path.getParent());javax.imageio.ImageIO.write(png,"png",path.toFile());
                        }
                    }
                }
                assertNotNull(ViewManager.load("component/task_dialog"));
                java.util.concurrent.atomic.AtomicReference<Throwable> dialogError=new java.util.concurrent.atomic.AtomicReference<>();
                Platform.runLater(()->{
                    try {
                        Stage dialog=(Stage)javafx.stage.Window.getWindows().stream().filter(w->w instanceof Stage s&&"Chi tiết công việc".equals(s.getTitle())).findFirst().orElseThrow();
                        assertTrue(dialog.getScene().getRoot().lookupAll(".text-field").size()>=3);
                        dialog.close();
                    } catch(Throwable e) { dialogError.set(e); for(var window:java.util.List.copyOf(javafx.stage.Window.getWindows())) if(window!=stage) window.hide(); }
                });
                com.taskflow.controller.TaskDialogController.open(moving,fixture.pid,null,null);
                if(dialogError.get()!=null)throw new AssertionError(dialogError.get());
            } finally {stage.close();}
            return null;
        });Platform.runLater(check);check.get(45,TimeUnit.SECONDS);
    }
}
