package com.taskflow.ui.component;
import com.taskflow.MainApp;
import com.taskflow.model.*;
import com.taskflow.controller.*;
import com.taskflow.ui.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
public final class QuickSearchDialog {
    private QuickSearchDialog() {}
    public static void open(){
        MainApp a=MainApp.app;TextField query=new TextField();query.setPromptText("Tìm task hoặc project…");ListView<Object> results=new ListView<>();results.setPrefSize(650,400);results.setPlaceholder(Ui.muted("Không có kết quả"));
        var tasks=a.tasks.list();var projects=a.projects.list();
        Runnable search=()->{String q=query.getText().toLowerCase(java.util.Locale.ROOT);results.getItems().clear();results.getItems().addAll(projects.stream().filter(p->p.name().toLowerCase(java.util.Locale.ROOT).contains(q)).toList());results.getItems().addAll(tasks.stream().filter(t->t.title().toLowerCase(java.util.Locale.ROOT).contains(q)).limit(50).toList());};query.textProperty().addListener((o,x,y)->search.run());search.run();
        VBox box=Ui.page("Tìm kiếm nhanh",query,results);javafx.stage.Stage stage=Ui.modal("Tìm kiếm · Ctrl+K",box);
        Runnable open=()->{Object item=results.getSelectionModel().getSelectedItem();if(item==null)return;stage.close();if(item instanceof Task t)TaskDialogController.open(t.id(),t.projectId(),null,null);if(item instanceof Project p){MainLayoutController.current.selectedProject=p.id();MainLayoutController.current.navigate("board");}};
        results.setOnMouseClicked(e->{if(e.getClickCount()==2)open.run();});results.setOnKeyPressed(e->{if(e.getCode()==javafx.scene.input.KeyCode.ENTER)open.run();});stage.show();query.requestFocus();
    }
}
