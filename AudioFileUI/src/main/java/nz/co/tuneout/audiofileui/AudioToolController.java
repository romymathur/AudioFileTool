package nz.co.tuneout.audiofileui;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.stage.DirectoryChooser;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;
import javafx.scene.control.TextField;
import nz.co.tuneout.audiofilecontrols.AudioNavigator;
import nz.co.tuneout.audiofilecontrols.SaveAudioEvent;
import nz.co.tuneout.audiofilecontrols.SaveAudioSegment;
import nz.co.tuneout.audiofileui.appSettings.AppSettings;
import nz.co.tuneout.utils.FolderInfo;
import nz.co.tuneout.utils.FolderUtils;

import javax.sound.sampled.*;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.*;

import java.io.File;
import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

///
/// Folder structure for audio files
///     Root folder
///     -- raw_audio
///         -- processing
///     -- processed
///     -- audio_segments
///         -- PersonX
///             -- Metadata.json
///             -- Signature
///             -- Validated
///             -- Captured
///
public class AudioToolController implements Initializable {
    //region [Category: Variables]
    @FXML
    private BorderPane panePrimary;
    @FXML
    private TextField txtSourceFolder;
    @FXML
    private VBox vboxControls;
    @FXML
    private Label lblCurrTrack;
    @FXML
    private Label lblStatus;
    @FXML
    private StackPane paneNavigator;
    @FXML
    private Button btnAddSaveControl;
    @FXML
    private Button btnStartProcessing;

    private Stage stage;
    private AudioNavigator navigator;

    private boolean seeking;
    private List<Path> rawFiles = null;
    private int currAudioFile;
    private byte[] audioBytes;
    private AudioFormat monoFormat;

    //endregion [Category: Variables]

    //region [Category: Initialization]
    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        navigator = new AudioNavigator();
        paneNavigator.getChildren().add(navigator);
        btnAddSaveControl.setOnAction(this::onAddSaveControlClicked);
        btnStartProcessing.setOnAction(this::onStartProcessingClicked);
        txtSourceFolder.setText(AppSettings.getSourceFolder());
        this.onAddSaveControlClicked(null);
    }
    public void setStage(Stage stage) {
        this.stage = stage;
        panePrimary.prefWidthProperty().bind(stage.widthProperty());
        panePrimary.prefHeightProperty().bind(stage.heightProperty());
    }
    //endregion [Category: Initialization]

    //region [Category: Handlers]
    public void onWindowCloseRequest(WindowEvent ignored) {
        AppSettings.exportToFile("settings.txt");
    }
    private void onSelectSourceFolder(ActionEvent event) {
        DirectoryChooser directoryChooser = new DirectoryChooser();
        // Set dialog title
        directoryChooser.setTitle("Select directory with audio files for processing");
        // Set initial directory (e.g. user's home folder)
        if (txtSourceFolder.getText().isEmpty()) {
            directoryChooser.setInitialDirectory(new File(System.getProperty("user.home")));
        } else {
            directoryChooser.setInitialDirectory(new File(txtSourceFolder.getText()));
        }
        // Show the dialog — returns null if user cancels
        File selectedDirectory = directoryChooser.showDialog(this.stage);
        if (selectedDirectory != null) {
            txtSourceFolder.setText(selectedDirectory.getAbsolutePath());
            AppSettings.setSourceFolder(selectedDirectory.getAbsolutePath());
        }
    }
    private void onStartProcessingClicked(ActionEvent event) {
        if(rawFiles == null) {
            try {
                // List all files in the folder and save them in a list
                rawFiles = Files.list(Paths.get(txtSourceFolder.getText(), FolderUtils.FOLDER_SOURCE))
                        .filter(Files::isRegularFile)
                        .toList();
                currAudioFile = 0;
            }catch (IOException e) {
                e.printStackTrace();
            }
        }
        processNextFile();
    }
    private void processNextFile() {
        if(currAudioFile >= rawFiles.size())return;
        // Create a save segment control
        File audioFile = new File(Paths.get(txtSourceFolder.getText(), FolderUtils.FOLDER_SOURCE,
                rawFiles.get(currAudioFile).toString()).toAbsolutePath().toString());
        currAudioFile++;
        // Locate the first source audio and set it up to play
        extractAudioAsBytes(audioFile);
        navigator.loadMedia(audioFile);
    }
    private void onAddSaveControlClicked(ActionEvent event) {
        SaveAudioSegment saveControl = new SaveAudioSegment(stage, Paths.get(txtSourceFolder.getText(),
                FolderUtils.FOLDER_DESTINATION).toAbsolutePath().toString());
        saveControl.setSaveAudioEventListener(this::saveAudioEventHandler);
        this.vboxControls.getChildren().add(saveControl);
    }
    private void onAudioFinishedHandler(){
        processNextFile();
    }
    private void saveAudioEventHandler(SaveAudioEvent event) {
        System.out.println("save requested for folder: " + event.getFolderName());
        double startSecs = navigator.getStartPosition();
        double endSecs = navigator.getEndPosition();
        try {
            // Open the info file and read the last id number from file.
            FolderInfo info = new FolderInfo(Paths.get(event.getFolderName(), FolderInfo.INFO_FILE_NAME).toString());
            File outputFolder = new File(Paths.get(txtSourceFolder.getText(), FolderUtils.FOLDER_DESTINATION,
                    event.getFolderName(), FolderUtils.FOLDER_CAPTURED).toAbsolutePath().toString());
            int lastFileId = info.getInt(outputFolder.toString(), 0)+1;
            File outputFile = new File(Paths.get(outputFolder.toString(), String.format("Audio%03d", lastFileId)).toString());
            info.set(FolderInfo.KEY_LAST_FILE, lastFileId);
            info.save();

            AudioInputStream outStream = getAudioInputStream(startSecs, endSecs);
            AudioSystem.write(outStream, AudioFileFormat.Type.WAVE, outputFile);
            System.out.println("Saved: " + outputFile.getPath());
            System.out.println("Duration: " + (endSecs - startSecs) + " seconds");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
    //endregion [Category: Handlers]

    //region [Category: Helpers]
    private void extractAudioAsBytes(File inputFile) {
        try (AudioInputStream rawStream = AudioSystem.getAudioInputStream(inputFile)) {
            AudioFormat rawFormat = rawStream.getFormat();
            // --- Step 1: Decode MP3 to PCM ---
            AudioFormat pcmFormat = new AudioFormat(
                    AudioFormat.Encoding.PCM_SIGNED,
                    rawFormat.getSampleRate() == -1 ? 44100 : rawFormat.getSampleRate(),
                    16,
                    rawFormat.getChannels() == -1 ? 2 : rawFormat.getChannels(),
                    rawFormat.getChannels() == -1 ? 4 : rawFormat.getChannels() * 2,
                    rawFormat.getSampleRate() == -1 ? 44100 : rawFormat.getSampleRate(),
                    false
            );

            try (AudioInputStream pcmStream = AudioSystem.getAudioInputStream(pcmFormat, rawStream)) {

                // --- Step 2: Convert to Mono ---
                monoFormat = new AudioFormat(
                        AudioFormat.Encoding.PCM_SIGNED,
                        pcmFormat.getSampleRate(),
                        16,
                        1,    // mono
                        2,
                        pcmFormat.getSampleRate(),
                        false
                );
                AudioInputStream monoStream = toMono(pcmStream, pcmFormat, monoFormat);
                this.audioBytes = monoStream.readAllBytes();

            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        } catch (UnsupportedAudioFileException | IOException e) {
            throw new RuntimeException(e);
        }
    }
    // create a fresh stream from bytes whenever needed
    private AudioInputStream getFreshStream() {
        ByteArrayInputStream bais = new ByteArrayInputStream(audioBytes);
        return new AudioInputStream(bais, monoFormat, audioBytes.length / monoFormat.getFrameSize());
    }

    private String getNextFilename(File parentFolder){
        // Update the last number on file.
        return "";
    }
    private AudioInputStream getAudioInputStream(double startSecs, double endSecs) throws IOException {
        AudioInputStream inputStream = getFreshStream();

        long startFrame = (long) (startSecs * monoFormat.getSampleRate());
        long endFrame = (long) (endSecs * monoFormat.getSampleRate());
        long numFrames = endFrame - startFrame;
        int frameSize = monoFormat.getFrameSize();

        inputStream.skip(startFrame * frameSize);

        // --- Read segment ---
        byte[] buffer = new byte[(int) (numFrames * frameSize)];
        int bytesRead = inputStream.read(buffer, 0, buffer.length);

        // --- Write WAV ---
        ByteArrayInputStream bais = new ByteArrayInputStream(buffer, 0, bytesRead);
        return new AudioInputStream(bais, monoFormat, bytesRead / frameSize);
    }
    private AudioInputStream toMono(
            AudioInputStream stereoStream,
            AudioFormat stereoFormat,
            AudioFormat monoFormat) throws Exception {

        int channels = stereoFormat.getChannels();
        if (channels == 1) return stereoStream; // already mono

        byte[] stereoBytes = stereoStream.readAllBytes();
        int sampleSize = stereoFormat.getSampleSizeInBits() / 8;
        int frameSize = stereoFormat.getFrameSize();
        int numFrames = stereoBytes.length / frameSize;

        byte[] monoBytes = new byte[numFrames * sampleSize];

        for (int i = 0; i < numFrames; i++) {
            int offset = i * frameSize;

            // read left and right 16-bit little endian samples
            short left = (short) ((stereoBytes[offset + 1] << 8) | (stereoBytes[offset] & 0xFF));
            short right = (short) ((stereoBytes[offset + 3] << 8) | (stereoBytes[offset + 2] & 0xFF));

            // average to mono
            short mono = (short) ((left + right) / 2);

            // write mono sample
            int monoOffset = i * sampleSize;
            monoBytes[monoOffset] = (byte) (mono & 0xFF);
            monoBytes[monoOffset + 1] = (byte) ((mono >> 8) & 0xFF);
        }

        ByteArrayInputStream bais = new ByteArrayInputStream(monoBytes);
        return new AudioInputStream(bais, monoFormat, numFrames);
    }
    private static float getSampleRate(AudioFormat format) {
        float rate = format.getSampleRate();
        return rate == -1 ? 44100f : rate; // default to 44100 if unknown
    }
    private static int getChannels(AudioFormat format) {
        int channels = format.getChannels();
        return channels == -1 ? 2 : channels; // default to stereo if unknown
    }
    //endregion [Category: Helpers]

}
