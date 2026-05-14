package nz.co.tuneout.audiofilecontrols;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.layout.HBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import nz.co.tuneout.utils.FolderUtils;

import java.io.IOException;
import java.net.URL;
import java.nio.file.*;
import java.util.Comparator;
import java.util.ResourceBundle;
import java.util.regex.Pattern;

public class SaveAudioSegment extends HBox implements Initializable {

    //region [Category: Variables]
    @FXML
    public Button btnSaveAudio;
    @FXML
    public ChoiceBox<String> choiceExisting;
    @FXML
    public Button btnRename;

    private final String sourceFolder;
    private String currFolderName;
    private final Stage primaryStage;
    private final String CHOICE_PLACEHOLDER = "-- Select --";

    private SaveAudioEventListener saveAudioEventListener;

    //endregion [Category: Variables]
    //region [Category: Setup]
    public SaveAudioSegment(Stage primaryStage, String sourceFolder){
        super();
        this.sourceFolder = sourceFolder;
        this.primaryStage = primaryStage;
        try{
            Files.createDirectories(Paths.get(sourceFolder));
            FXMLLoader loader = new FXMLLoader(getClass().getResource("SaveAudioSegment.fxml"));
            loader.setController(this);
            Node n = loader.load();
            this.getChildren().add(n);
        }catch(Exception ex){
            System.out.println(ex.getMessage());
            ex.printStackTrace();
        }
    }
    /**
     */
    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        // Load names of existing named folders
        choiceExisting.getItems().add(CHOICE_PLACEHOLDER);
        Pattern pattern = Pattern.compile("^(?!Person\\d{3}$).*$");
        choiceExisting.getItems().addAll(FolderUtils.getMatchingEntries(sourceFolder, pattern, false, true));
        choiceExisting.setValue(CHOICE_PLACEHOLDER);
        choiceExisting.setOnAction(this::onCheckboxValueChanged);
        pattern = Pattern.compile("^Person(\\d{3})$");
        String nextGenericFolder = String.format("Person%03d", FolderUtils.getNextNumberForPattern(sourceFolder,
                pattern, false, true));
        createFolderStructure(Paths.get(sourceFolder, nextGenericFolder).toString());
        this.currFolderName = nextGenericFolder;
        btnSaveAudio.setText("Save as " + currFolderName);
    }
    public void setSaveAudioEventListener(SaveAudioEventListener listener){this.saveAudioEventListener = listener;}
    //endregion [Category: Setup]

    //region [Category: UI management]
    private void onCheckboxValueChanged(ActionEvent e){
        if(choiceExisting.getValue().equals(CHOICE_PLACEHOLDER)){
            return;
        }
        // Delete the empty folder created
        Path folderPath = Paths.get(sourceFolder, currFolderName);
        try {
            Files.walk(folderPath)
                    .sorted(Comparator.reverseOrder()) // delete contents before parent
                    .forEach(path -> {
                        try {
                            Files.delete(path);
                        } catch (IOException ex) {
                            ex.printStackTrace();
                        }
                    });
        } catch (IOException ex) {
            ex.printStackTrace();
        }

        currFolderName = choiceExisting.getValue();
        btnSaveAudio.setText("Save as " + currFolderName);
        btnRename.setDisable(true);
    }
    public void btnRenameClicked(ActionEvent e){
        try {
            Stage dialog = new Stage();
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.initOwner(primaryStage);
            dialog.setTitle("Rename audio folder");

            FXMLLoader loader = new FXMLLoader(getClass().getResource("EnterName.fxml"));
            Parent root = loader.load();
            EnterNameController controller = loader.getController();
            controller.setStage(dialog);

            dialog.setScene(new Scene(root));
            dialog.showAndWait();
            String result = controller.getResult();
            if(result != null) {
                Path oldPath = Paths.get(sourceFolder, currFolderName);
                Path newPath = Paths.get(sourceFolder, result);

                //Rename the current audio folder
                Files.move(oldPath, newPath, StandardCopyOption.REPLACE_EXISTING);
                // point the control to the new name.
                currFolderName = result;
                btnSaveAudio.setText("Save as " + currFolderName);
            }
        }catch(IOException ex){
            ex.printStackTrace();
        }
    }
    public void btnSaveAudioClicked(ActionEvent event){
        if(saveAudioEventListener != null){
            saveAudioEventListener.onSaveAudioEvent(new SaveAudioEvent(currFolderName));
        }
    }
    //endregion [Category: UI management]

    //region [Category: Private methods]
//    private String nextGenericFolder(String rootFolder){
//        int lastFolder = 0;
//        try {
//            Pattern pattern = Pattern.compile("^Person(\\d{3})$");
//
//            List<Path> matchingFolders = Files.list(Paths.get(rootFolder))
//                    .filter(Files::isDirectory)
//                    .filter(path -> pattern.matcher(path.getFileName().toString()).matches())
//                    .toList();
//            for (Path folder : matchingFolders) {
//                Matcher matcher = pattern.matcher(folder.getFileName().toString());
//                if (matcher.matches()) {
//                    int number = Integer.parseInt(matcher.group(1)); // extracts "001" → 1
//                    if(number > lastFolder)
//                        lastFolder = number;
//                }
//            }
//        }catch (IOException e){
//            e.printStackTrace();
//        }
//        return String.format("Person%03d", ++lastFolder);
//    }
    private void createFolderStructure(String newFolderName){
        Path folder = Paths.get(newFolderName);
        try {
            Files.createDirectories(folder);
            Path subFolder = Paths.get(newFolderName, FolderUtils.FOLDER_SIGNATURE);
            if(!Files.exists(subFolder)) {Files.createDirectory(subFolder);}
            subFolder = Paths.get(newFolderName, FolderUtils.FOLDER_VALIDATED);
            if(!Files.exists(subFolder)) {Files.createDirectory(subFolder);}
            subFolder = Paths.get(newFolderName, FolderUtils.FOLDER_CAPTURED);
            if(!Files.exists(subFolder)) {Files.createDirectory(subFolder);}
        }catch (Exception ex){
            System.out.println("Unable to create folder structure for " + newFolderName);
        }
    }
//    private List<String> getNamedFolders(String rootFolder){
//        Pattern pattern = Pattern.compile("^(?!Person\\d{3}$).*$");
//        try {
//            List<Path> foundPaths = Files.list(Paths.get(rootFolder))
//                    .filter(Files::isDirectory)
//                    .filter(path -> pattern.matcher(path.getFileName().toString()).matches())
//                    .filter(path-> !path.equals(rootFolder))
//                    .toList();
//            return foundPaths.stream()
//                    .map(path->path.getFileName().toString())
//                    .collect(Collectors.toList());
//        }
//        catch  (IOException e){
//            e.printStackTrace();
//        }
//        return new ArrayList<String>();
//    }
    //endregion [Category: Private methods]
}
