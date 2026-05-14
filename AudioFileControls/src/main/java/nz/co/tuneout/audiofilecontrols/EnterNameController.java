package nz.co.tuneout.audiofilecontrols;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.net.URL;
import java.util.ResourceBundle;

public class EnterNameController implements Initializable {

    //region [Category: Variables]
    @FXML
    public Button btnCancel;
    @FXML
    public Button btnOk;
    @FXML
    public TextField textNewName;
    private String result;
    private Stage stage;


    //endregion [Category: Variables]
    //region [Category: Setup]
    public EnterNameController(){
        super();
    }
    public void setStage(Stage primaryStage){
        this.stage = primaryStage;
    }
    public String getResult(){
        return result;
    }
    /**
     */
    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        textNewName.textProperty().setValue("");
    }
    //endregion [Category: Setup]

    //region [Category: UI management]
    public void btnOkClicked(ActionEvent e){
        result = textNewName.getText();
        stage.close();
    }
    public void btnCancelClicked(ActionEvent e){
        result = null;
        stage.close();
    }
    //endregion [Category: UI management]

}
