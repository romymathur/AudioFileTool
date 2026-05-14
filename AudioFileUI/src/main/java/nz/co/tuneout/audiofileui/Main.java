package nz.co.tuneout.audiofileui;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import nz.co.tuneout.audiofileui.appSettings.AppSettings;


//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
public class Main extends Application {
    //    public static AppSettings settings;
    public static void main(String[] args) {
        launch(Main.class, args);
    }


    @Override
    public void start(Stage stage) throws Exception {
        try {
//             settings = new AppSettings();
            AppSettings.importFromFile("settings.txt");
            FXMLLoader loader = new FXMLLoader(getClass().getResource("AudioTool.fxml"));
            Parent root = loader.load();
            AudioToolController controller = loader.getController();
            controller.setStage(stage);
            Scene scene = new Scene(root);
//			scene.getStylesheets().add(getClass().getResource("application.css").toExternalForm());
            stage.setTitle("Audio file splitter");
            stage.setScene(scene);
            stage.setWidth(800);
            stage.setHeight(600);
            scene.getWindow().setOnCloseRequest(controller::onWindowCloseRequest);
            stage.show();
        }catch(Exception e){
            System.out.println("Error follows::::");
            System.out.println(e.getMessage());
            e.printStackTrace();
        }
    }
}