package nz.co.tuneout.audiofilecontrols;

import javafx.application.Platform;
import javafx.beans.property.FloatProperty;
import javafx.beans.property.SimpleFloatProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.paint.Color;
import javafx.scene.shape.Polygon;
import javafx.util.Duration;

import javax.sound.sampled.*;
import java.io.IOException;
import java.net.URL;
import java.util.EventListener;
import java.util.ResourceBundle;
import java.io.File;
import javafx.scene.media.MediaPlayer.Status;

public class AudioNavigator extends VBox implements Initializable {

    //region [Category: Variables]
    private MediaPlayer mediaPlayer;
    @FXML
    public Pane paneCanvas;
    @FXML
    public Canvas canvas;
    @FXML
    public Polygon tabStart;
    @FXML
    public Polygon tabEnd;
    @FXML
    public Polygon tabCurrent;
    @FXML
    public Polygon polyMark;
    @FXML
    public Label lblAudioFileSize;
    @FXML
    public Label lblAudioStartPosition;
    @FXML
    public Label lblAudioEndPosition;
    @FXML
    public Label lblAudioCurrentPosition;

    @FXML
    public Button btnReset;
    @FXML
    public Button btnPlay;
    @FXML
    public Button btnPause;
    @FXML
    public Button btnStop;
    @FXML
    public Button btnPrevMark;
    @FXML
    public Button btnMark;
    @FXML
    public Button btnNext;
    @FXML
    public Button btnRewind5;
    @FXML
    public Button btnRewind2;
    @FXML
    public Button btnRewind1;
    @FXML
    public Button btnFwd1;
    @FXML
    public Button btnFwd5;

    // Current position as a fraction of total time.
    private Duration lastMark;
    private final StringProperty statusProperty = new SimpleStringProperty();
    private double mouseAnchorX;
    private final double padding = 25.0;
    private EventListener audioFinishedEventListener;
    //endregion [Category: Variables]
    //region [Category: Setup]
    public AudioNavigator(){
        super();
        try{
            FXMLLoader loader = new FXMLLoader(getClass().getResource("AudioNavigator.fxml"));
            loader.setController(this);
            Node n = loader.load();
            this.getChildren().add(n);
        }catch(Exception ex){
            System.out.println(ex.getMessage());
        }
    }
    public void loadMedia(File audioFile){
        // Dispose old player
        if (mediaPlayer != null) {
            mediaPlayer.stop();
            mediaPlayer.dispose();
        }

//        lblTrack.setText(file.getName());
//        statusLabel.setText("LOADING…");
        lblAudioCurrentPosition.setText("0:00");
        lblAudioEndPosition.setText("0:00");
        lastMark = Duration.ZERO;

        Media media  = new Media(audioFile.toURI().toString());
        mediaPlayer   = new MediaPlayer(media);
//        mediaPlayer.setVolume(volumeSlider.getValue());

        mediaPlayer.setOnPlaying(()->{

        });
        // Ready
        mediaPlayer.setOnReady(() -> {
            Duration total = mediaPlayer.getTotalDuration();
            Platform.runLater(() -> {

                this.lblAudioEndPosition.setLayoutX(tabEnd.getLayoutX() - 20);
                this.lblAudioEndPosition.setLayoutY(5);
                this.lblAudioEndPosition.setVisible(true);
                this.lblAudioEndPosition.setText(DurationFormatter.formatDuration(total));

                this.lblAudioStartPosition.setLayoutX(tabStart.getLayoutX() - 20);
                this.lblAudioStartPosition.setLayoutY(5);
                this.lblAudioStartPosition.setVisible(true);
                this.lblAudioStartPosition.setText("0:00");

                setStatusMessage("READY");
                refreshCanvas();
                updateButtons();
            });
        });
        mediaPlayer.setOnPaused(this::updateButtons);

        // Current-time ticker
        mediaPlayer.currentTimeProperty().addListener((obs, oldTime, newTime) -> {
            Platform.runLater(() -> {
                Duration total = mediaPlayer.getTotalDuration();
                this.lblAudioCurrentPosition.setLayoutX(getDurationOffset(mediaPlayer.getCurrentTime()));
                lblAudioCurrentPosition.setText(DurationFormatter.formatDuration(newTime));
                this.tabCurrent.setLayoutX(getDurationOffset(mediaPlayer.getCurrentTime()));
                updateButtons();
            });
        });

        // End of media
        mediaPlayer.setOnEndOfMedia(() -> Platform.runLater(() -> {
            setStatusMessage("FINISHED");
            if(audioFinishedEventListener != null){
                audioFinishedEventListener.notify();
            }
            updateButtons();
        }));

        // Error
        mediaPlayer.setOnError(() -> Platform.runLater(() ->
                setStatusMessage("ERROR: " + mediaPlayer.getError().getMessage())));
    }
    /**
     */
    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        this.tabStart.getPoints().clear();
//        this.tabStart.getPoints().addAll(0.0, 0.0, -15.0, 0.0, -15.0, 30.0, 0.0, 40.0);
        this.tabEnd.getPoints().clear();
//        this.tabEnd.getPoints().addAll(0.0, 0.0, 15.0, 0.0, 15.0, 30.0, 0.0, 40.0);
        this.tabCurrent.getPoints().clear();
        this.tabCurrent.getPoints().addAll(0.0, 0.0, 10.0, 30.0, -10.0, 30.0);
        this.polyMark.getPoints().clear();
        int width = 4;
        this.polyMark.getPoints().addAll(-4.0, 10.0, -1.0, 10.0,
                                                -1.0, -10.0, -4.0, -10.0, -4.0, -11.0, 4.0, -11.0, 4.0, -10.0, 1.0, -10.0,
                                                1.0, 10.0, 4.0, 10.0, 4.0, 11.0, -4.0, 11.0);
//        this.polyMark.getPoints().addAll(-1.0, 0.0, -1.0, 5.0, 1.0, 5.0, 1.0, 0.0, 5.0, -15.0, -5.0, -15.0);
        this.polyMark.setLayoutX(getStartOffset());
        this.polyMark.setLayoutY(50);
        this.polyMark.setVisible(false);

        this.canvas.widthProperty().bind(this.widthProperty());
        this.canvas.widthProperty().addListener((a, b, c) ->refreshCanvas());
        this.updateButtons();
        this.paneCanvas.setDisable(false);
        this.tabStart.setLayoutX(getStartOffset());
        this.tabStart.setLayoutY(padding);
        this.tabEnd.setLayoutX(getEndOffset());
        this.tabEnd.setLayoutY(padding);
        this.tabCurrent.setLayoutX(padding);
        this.lblAudioStartPosition.setLayoutX(tabStart.getLayoutX() - 20);
        this.lblAudioStartPosition.setLayoutY(5);
        this.lblAudioStartPosition.setVisible(true);
        this.lblAudioCurrentPosition.setLayoutX(getStartOffset());
        this.lblAudioCurrentPosition.setLayoutY(90.0);
        this.lblAudioCurrentPosition.setVisible(true);
        this.refreshCanvas();

        this.widthProperty().addListener(new ChangeListener<Number>() {
            @Override
            public void changed(ObservableValue<? extends Number> observableValue, Number number, Number t1) {
                tabStart.setLayoutX(getStartOffset());
                tabStart.setLayoutY(padding);
                tabEnd.setLayoutX(getEndOffset());
                tabEnd.setLayoutY(padding);
                lblAudioFileSize.setLayoutX(getEndOffset()-25);
                lblAudioFileSize.setLayoutY(80.0);
                lblAudioFileSize.setVisible(true);
            }
        });
        // Support drag drop for the start and end tabs.
        // Record the initial position when mouse is pressed
        tabStart.setOnMousePressed(e -> {
            mouseAnchorX = e.getSceneX() - tabStart.getLayoutX();
            tabStart.setStroke(Color.RED);
            tabStart.setFill(Color.RED);
        });

        // Update the layout position while dragging
        tabStart.setOnMouseDragged(e -> {
            if(e.getSceneX() < mouseAnchorX + padding) {
                tabStart.setLayoutX(padding);
            }
            else if(e.getSceneX()-mouseAnchorX > getEndOffset()) {
                tabStart.setLayoutX(getEndOffset());
            }
            else {

                tabStart.setLayoutX(e.getSceneX() - mouseAnchorX);
            }
            lblAudioStartPosition.setLayoutX(tabStart.getLayoutX() - 10);
            lblAudioStartPosition.setLayoutY(5);
            updateControls();
        });
        tabStart.setOnMouseReleased(e->{
            tabStart.setStroke(Color.BLUE);
            tabStart.setFill(Color.BLUE);
        });
        tabEnd.setOnMousePressed(e -> {
            mouseAnchorX = e.getSceneX() - tabEnd.getLayoutX();
            tabEnd.setStroke(Color.RED);
            tabEnd.setFill(Color.RED);
        });
        tabEnd.setOnMouseReleased(e->{
            tabEnd.setStroke(Color.BLUE);
            tabEnd.setFill(Color.BLUE);
        });
        // Update the layout position while dragging
        tabEnd.setOnMouseDragged(e -> {
            if(e.getSceneX()-mouseAnchorX < getStartOffset()) {
                tabEnd.setLayoutX(getStartOffset());
            }
            else if(e.getSceneX() - mouseAnchorX > canvas.getWidth() - padding) {
                tabEnd.setLayoutX(canvas.getWidth() - padding);
            }
            else {
                tabEnd.setLayoutX(e.getSceneX() - mouseAnchorX);
            }
            lblAudioEndPosition.setLayoutX(tabEnd.getLayoutX() - 10);
            lblAudioEndPosition.setLayoutY(5);
            updateControls();
        });

    }
    //endregion [Category: Setup]

    //region [Category: UI management]
    private void updateControls(){
        this.tabStart.setLayoutX(getDurationOffset(Duration.ZERO));
        this.tabEnd.setLayoutX(getDurationOffset(mediaPlayer.getTotalDuration()));
        this.lblAudioStartPosition.setLayoutX(tabStart.getLayoutX() - 20);
        this.lblAudioEndPosition.setLayoutX(tabEnd.getLayoutX() - 20);
        this.tabCurrent.setLayoutX(getDurationOffset(mediaPlayer.getCurrentTime()));
        this.lblAudioCurrentPosition.setLayoutX(tabCurrent.getLayoutX());
    }
    private void refreshCanvas(){
        GraphicsContext gc = canvas.getGraphicsContext2D();
        // Fill background with color
        gc.setFill(Color.BLACK);
        gc.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());
        gc.setStroke(Color.LIGHTBLUE);
        gc.strokeRect(0, 0, canvas.getWidth(), canvas.getHeight());
        gc.setLineWidth(1.0);
        gc.strokeLine(padding, padding+40, canvas.getWidth() - padding, padding+40);
        if(mediaPlayer != null){
            // Select the correct scaling to use for ticks
            double travelPerSecond = scaleWidth()/mediaPlayer.getTotalDuration().toSeconds();
            int secondsPerTick;
            if(travelPerSecond >= 30){
                // Use seconds to mark the scale
                secondsPerTick = 1;
            }
            else if(travelPerSecond >= 3){
                // Use 10 seconds to mark the scale
                secondsPerTick = 10;
            }
            else {
                // Use 1 minute to mark the scale
                secondsPerTick = 60;
            }
            gc.setFill(Color.WHITE);
            gc.setFont(javafx.scene.text.Font.font("Arial", 16));
            for(int i=0; i<= mediaPlayer.getTotalDuration().toSeconds()/secondsPerTick; i++){
                double position = padding+(i*travelPerSecond*secondsPerTick);
                gc.strokeLine(position, padding, position, padding+40);
                gc.fillText(String.format("%s s", i*secondsPerTick), position-10, padding+55);
            }
        }

    }
    private void updateButtons() {
        Platform.runLater(()->{
            Status status;
            int secondsPlayed = 0;
            int secondsRemaining = 0;
            if(mediaPlayer == null) {
                status = Status.DISPOSED;
            }
            else {
                status = mediaPlayer.getStatus();
                secondsPlayed = (int)mediaPlayer.getCurrentTime().toSeconds();
                secondsRemaining = (int)(mediaPlayer.getTotalDuration().subtract(mediaPlayer.getCurrentTime()).toSeconds());
            }
            btnPlay.setDisable(status == Status.PLAYING || status == Status.DISPOSED );
            btnFwd1.setDisable(status == Status.DISPOSED || secondsRemaining < 1);
            btnFwd5.setDisable(status == Status.DISPOSED || secondsRemaining < 5);
            btnRewind1.setDisable(status == Status.DISPOSED || secondsPlayed < 1);
            btnRewind2.setDisable(status == Status.DISPOSED || secondsPlayed < 2);
            btnRewind5.setDisable(status == Status.DISPOSED || secondsPlayed < 5);
            btnReset.setDisable(status == Status.DISPOSED || mediaPlayer.getCurrentTime() == Duration.ZERO);
            btnPrevMark.setDisable(status == Status.DISPOSED);
            btnPause.setDisable(status == Status.DISPOSED || status == Status.STOPPED || status == Status.PAUSED || status == Status.READY);
            btnStop.setDisable(status == Status.DISPOSED || status == Status.STOPPED || status == Status.PAUSED || status == Status.READY);
            btnNext.setDisable(status == Status.DISPOSED);
        });
    }
    //endregion [Category: UI management]

    //region [Category: Audio scale management]
    private double scaleWidth(){
        return this.canvas.getWidth() - (this.padding)*2 ;
    }
    private double getDurationOffset(Duration duration){
        return duration.toSeconds()*this.scaleWidth()/mediaPlayer.getTotalDuration().toSeconds() + this.padding;
    }
    private double getStartOffset(){
        return this.padding;
    }
    private double getEndOffset(){
        return this.scaleWidth() + this.padding;
    }
    //endregion [Category: Audio scale management]

    //region [Category: Playback]
    public void btnPauseClicked(ActionEvent actionEvent) {
        mediaPlayer.pause();
    }
    public void btnStopClicked(ActionEvent actionEvent) {
        mediaPlayer.stop();
        mediaPlayer.seek(Duration.ZERO);
    }
    public void btnResetClicked(ActionEvent actionEvent) {
        mediaPlayer.stop();
        mediaPlayer.seek(Duration.ZERO);
    }
    public void btnPlayClicked(ActionEvent event){
        mediaPlayer.play();
        this.setStatusMessage("PLAYING");
    }
    public void btnRewind1Clicked(ActionEvent actionEvent){
        if(mediaPlayer.getCurrentTime().toSeconds() < 1)
            return;
        mediaPlayer.seek(mediaPlayer.getCurrentTime().subtract(Duration.seconds(1)));
    }
    public void btnRewind2Clicked(ActionEvent actionEvent){
        if(mediaPlayer.getCurrentTime().toSeconds() < 2)
            return;
        mediaPlayer.seek(mediaPlayer.getCurrentTime().subtract(Duration.seconds(2)));
    }
    public void btnRewind5Clicked(ActionEvent actionEvent){
        if(mediaPlayer.getCurrentTime().toSeconds() < 5)
            return;
        mediaPlayer.seek(mediaPlayer.getCurrentTime().subtract(Duration.seconds(5)));
    }
    public void btnFwd5Clicked(ActionEvent actionEvent){
        if(mediaPlayer.getTotalDuration().toSeconds() - mediaPlayer.getCurrentTime().toSeconds() < 5)
            return;
        mediaPlayer.seek(mediaPlayer.getCurrentTime().add(Duration.seconds(5)));
    }
    public void btnFwd1Clicked(ActionEvent actionEvent){
        if(mediaPlayer.getTotalDuration().toSeconds() - mediaPlayer.getCurrentTime().toSeconds() < 1)
            return;
        mediaPlayer.seek(mediaPlayer.getCurrentTime().add(Duration.seconds(1)));
    }
    public void btnMarkClicked(ActionEvent actionEvent){
        lastMark = mediaPlayer.getCurrentTime();
        polyMark.setLayoutX(getDurationOffset(lastMark));
        this.polyMark.setVisible(true);
    }
    public void btnPrevMarkClicked(ActionEvent actionEvent){
        mediaPlayer.seek(lastMark);
    }
    public void btnNextClicked(ActionEvent actionEvent){
    }
    //endregion [Category: Playback]

    //region [Category: Properties]
    public double getStartPosition(){
        return lastMark.toSeconds();
    }
    public double getEndPosition(){
        return mediaPlayer.getCurrentTime().toSeconds();
    }
    public void setAudioFinishedEventListener(EventListener listener){
        this.audioFinishedEventListener = listener;
    }
    //endregion [Category: Properties]
    private void setStatusMessage(String status){
        statusProperty.setValue(status);
    }

}
