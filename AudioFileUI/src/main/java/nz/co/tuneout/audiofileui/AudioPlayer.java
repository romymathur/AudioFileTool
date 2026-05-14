package nz.co.tuneout.audiofileui;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.paint.Color;
import javafx.scene.shape.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.File;

public class AudioPlayer extends Application {

    // ── Media ────────────────────────────────────────────────────────────────
    private MediaPlayer mediaPlayer;

    // ── UI Controls ──────────────────────────────────────────────────────────
    private Label  trackLabel;
    private Label  currentTimeLabel;
    private Label  totalTimeLabel;
    private Slider seekSlider;
    private Slider volumeSlider;
    private Label  statusLabel;

    private Button playBtn;
    private Button pauseBtn;
    private Button stopBtn;
    private Button resumeBtn;
    private Button openBtn;

    // ── State ────────────────────────────────────────────────────────────────
    private boolean seeking = false;   // true while user drags the seek bar

    // ─────────────────────────────────────────────────────────────────────────
    @Override
    public void start(Stage stage) {
        stage.setTitle("JavaFX Audio Player");

        // ── Root ─────────────────────────────────────────────────────────────
        VBox root = new VBox(0);
        root.setStyle("""
            -fx-background-color: #1a1a2e;
            """);

        // ── Header bar ───────────────────────────────────────────────────────
        HBox header = new HBox();
        header.setPadding(new Insets(22, 28, 18, 28));
        header.setAlignment(Pos.CENTER_LEFT);
        header.setStyle("-fx-background-color: #16213e;");

        Text logo = new Text("♫  AUDIO PLAYER");
        logo.setFill(Color.web("#e94560"));
        logo.setFont(Font.font("Monospaced", FontWeight.BOLD, 16));

        openBtn = styledButton("Open File", "#e94560", "#c73652");
        openBtn.setOnAction(e -> openFile(stage));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        header.getChildren().addAll(logo, spacer, openBtn);

        // ── Track info ───────────────────────────────────────────────────────
        VBox trackBox = new VBox(6);
        trackBox.setPadding(new Insets(24, 28, 8, 28));
        trackBox.setAlignment(Pos.CENTER_LEFT);

        trackLabel = new Label("No track loaded");
        trackLabel.setStyle("""
            -fx-text-fill: #e0e0e0;
            -fx-font-size: 17px;
            -fx-font-weight: bold;
            -fx-font-family: 'Monospaced';
            """);

        statusLabel = new Label("STOPPED");
        statusLabel.setStyle("""
            -fx-text-fill: #e94560;
            -fx-font-size: 11px;
            -fx-font-family: 'Monospaced';
            -fx-font-weight: bold;
            """);

        trackBox.getChildren().addAll(trackLabel, statusLabel);

        // ── Waveform decoration (static visual) ──────────────────────────────
        Pane wavePane = buildWaveDecoration();
        wavePane.setPadding(new Insets(0, 28, 0, 28));

        // ── Time / seek row ──────────────────────────────────────────────────
        currentTimeLabel = new Label("0:00");
        totalTimeLabel   = new Label("0:00");
        styleTimeLabel(currentTimeLabel);
        styleTimeLabel(totalTimeLabel);

        seekSlider = new Slider(0, 1, 0);
        seekSlider.setMaxWidth(Double.MAX_VALUE);
        seekSlider.setStyle("""
            -fx-control-inner-background: #0f3460;
            -fx-accent: #e94560;
            """);
        HBox.setHgrow(seekSlider, Priority.ALWAYS);

        // User starts dragging
        seekSlider.setOnMousePressed(e  -> seeking = true);
        // User releases – seek to position
        seekSlider.setOnMouseReleased(e -> {
            if (mediaPlayer != null) {
                Duration target = mediaPlayer.getTotalDuration()
                        .multiply(seekSlider.getValue());
                mediaPlayer.seek(target);
            }
            seeking = false;
        });

        HBox seekRow = new HBox(10, currentTimeLabel, seekSlider, totalTimeLabel);
        seekRow.setAlignment(Pos.CENTER);
        seekRow.setPadding(new Insets(10, 28, 4, 28));

        // ── Volume row ───────────────────────────────────────────────────────
        Label volIcon  = new Label("🔊");
        volIcon.setStyle("-fx-font-size:14px;");

        volumeSlider = new Slider(0, 1, 0.8);
        volumeSlider.setPrefWidth(130);
        volumeSlider.setStyle("""
            -fx-control-inner-background: #0f3460;
            -fx-accent: #e94560;
            """);
        volumeSlider.valueProperty().addListener((obs, o, n) -> {
            if (mediaPlayer != null) mediaPlayer.setVolume(n.doubleValue());
        });

        Label volPct = new Label("80%");
        volPct.setStyle("-fx-text-fill:#888; -fx-font-size:11px; -fx-font-family:'Monospaced';");
        volumeSlider.valueProperty().addListener((obs, o, n) ->
                volPct.setText((int)(n.doubleValue()*100) + "%"));

        HBox volumeRow = new HBox(8, volIcon, volumeSlider, volPct);
        volumeRow.setAlignment(Pos.CENTER_RIGHT);
        volumeRow.setPadding(new Insets(0, 28, 14, 28));

        // ── Control buttons ──────────────────────────────────────────────────
        playBtn   = iconButton("▶  Play",   "#27ae60", "#1e8449");
        pauseBtn  = iconButton("⏸  Pause",  "#f39c12", "#d68910");
        resumeBtn = iconButton("↩  Resume", "#2980b9", "#1f618d");
        stopBtn   = iconButton("■  Stop",   "#e74c3c", "#c0392b");

        playBtn  .setOnAction(e -> play());
        pauseBtn .setOnAction(e -> pause());
        resumeBtn.setOnAction(e -> resume());
        stopBtn  .setOnAction(e -> stopPlayer());

        HBox controls = new HBox(14, playBtn, pauseBtn, resumeBtn, stopBtn);
        controls.setAlignment(Pos.CENTER);
        controls.setPadding(new Insets(8, 28, 28, 28));

        // Divider
        Separator sep = new Separator();
        sep.setStyle("-fx-background-color: #0f3460;");

        // ── Assemble ─────────────────────────────────────────────────────────
        root.getChildren().addAll(
                header, trackBox, wavePane,
                seekRow, volumeRow, sep, controls
        );

        updateButtonStates(false, false);   // nothing loaded yet

        Scene scene = new Scene(root, 560, 340);
        stage.setScene(scene);
        stage.setResizable(false);
        stage.show();
    }

    // ── File loading ──────────────────────────────────────────────────────────
    private void openFile(Stage stage) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Open Audio File");
        fc.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Audio Files",
                        "*.mp3", "*.wav", "*.aac", "*.m4a", "*.ogg", "*.flac"),
                new FileChooser.ExtensionFilter("All Files", "*.*")
        );
        File file = fc.showOpenDialog(stage);
        if (file == null) return;

        // Dispose old player
        if (mediaPlayer != null) {
            mediaPlayer.stop();
            mediaPlayer.dispose();
        }

        trackLabel.setText(file.getName());
        statusLabel.setText("LOADING…");
        currentTimeLabel.setText("0:00");
        totalTimeLabel.setText("0:00");
        seekSlider.setValue(0);

        Media  media  = new Media(file.toURI().toString());
        mediaPlayer   = new MediaPlayer(media);
        mediaPlayer.setVolume(volumeSlider.getValue());

        // Ready
        mediaPlayer.setOnReady(() -> {
            Duration total = mediaPlayer.getTotalDuration();
            Platform.runLater(() -> {
                totalTimeLabel.setText(formatDuration(total));
                setStatus("READY");
                updateButtonStates(true, false);
            });
        });

        // Current-time ticker
        mediaPlayer.currentTimeProperty().addListener((obs, oldTime, newTime) -> {
            if (!seeking) {
                Platform.runLater(() -> {
                    currentTimeLabel.setText(formatDuration(newTime));
                    Duration total = mediaPlayer.getTotalDuration();
                    if (total != null && total.greaterThan(Duration.ZERO)) {
                        seekSlider.setValue(newTime.toMillis() / total.toMillis());
                    }
                });
            }
        });

        // End of media
        mediaPlayer.setOnEndOfMedia(() -> Platform.runLater(() -> {
            setStatus("FINISHED");
            seekSlider.setValue(1.0);
            updateButtonStates(true, false);
        }));

        // Error
        mediaPlayer.setOnError(() -> Platform.runLater(() ->
                setStatus("ERROR: " + mediaPlayer.getError().getMessage())));
    }

    // ── Playback actions ──────────────────────────────────────────────────────
    private void play() {
        if (mediaPlayer == null) return;
        mediaPlayer.seek(Duration.ZERO);   // restart from beginning
        mediaPlayer.play();
        setStatus("PLAYING");
        updateButtonStates(true, true);
    }

    private void pause() {
        if (mediaPlayer == null) return;
        mediaPlayer.pause();
        setStatus("PAUSED");
        updateButtonStates(true, false);
    }

    private void resume() {
        if (mediaPlayer == null) return;
        mediaPlayer.play();
        setStatus("PLAYING");
        updateButtonStates(true, true);
    }

    public void stopPlayer() {
        if (mediaPlayer == null) return;
        mediaPlayer.stop();
        currentTimeLabel.setText("0:00");
        seekSlider.setValue(0);
        setStatus("STOPPED");
        updateButtonStates(true, false);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────
    private void setStatus(String text) {
        statusLabel.setText(text);
    }

    /** Enable/disable buttons based on state. */
    private void updateButtonStates(boolean loaded, boolean playing) {
        openBtn  .setDisable(false);
        playBtn  .setDisable(!loaded ||  playing);
        pauseBtn .setDisable(!loaded || !playing);
        resumeBtn.setDisable(!loaded ||  playing);
        stopBtn  .setDisable(!loaded);
    }

    /** Format a Duration as m:ss */
    private String formatDuration(Duration d) {
        if (d == null || d.isUnknown() || d.isIndefinite()) return "?:??";
        int totalSecs = (int) d.toSeconds();
        return String.format("%d:%02d", totalSecs / 60, totalSecs % 60);
    }

    // ── Styling helpers ───────────────────────────────────────────────────────
    private Button styledButton(String text, String bg, String hover) {
        Button b = new Button(text);
        b.setStyle(String.format("""
            -fx-background-color: %s;
            -fx-text-fill: white;
            -fx-font-size: 12px;
            -fx-font-weight: bold;
            -fx-font-family: 'Monospaced';
            -fx-padding: 7 16 7 16;
            -fx-background-radius: 4;
            -fx-cursor: hand;
            """, bg));
        b.setOnMouseEntered(e -> b.setStyle(b.getStyle()
                .replace(bg, hover)));
        b.setOnMouseExited(e -> b.setStyle(b.getStyle()
                .replace(hover, bg)));
        return b;
    }

    private Button iconButton(String text, String bg, String hover) {
        Button b = styledButton(text, bg, hover);
        b.setPrefWidth(115);
        return b;
    }

    private void styleTimeLabel(Label l) {
        l.setStyle("""
            -fx-text-fill: #aaaaaa;
            -fx-font-size: 12px;
            -fx-font-family: 'Monospaced';
            -fx-min-width: 38px;
            """);
        l.setAlignment(Pos.CENTER);
    }

    /** Static decorative waveform bars. */
    private Pane buildWaveDecoration() {
        HBox bars = new HBox(3);
        bars.setAlignment(Pos.BOTTOM_CENTER);
        bars.setPadding(new Insets(12, 28, 8, 28));
        bars.setStyle("-fx-background-color: transparent;");

        int[] heights = {
                6,10,18,24,14,30,20,12,26,8,
                22,16,28,10,20,14,26,8,18,12,
                30,6,24,16,22,10,28,14,20,8
        };
        for (int h : heights) {
            Rectangle bar = new Rectangle(6, h);
            double alpha = 0.18 + (h / 30.0) * 0.45;
            bar.setFill(Color.web("#e94560", alpha));
            bar.setArcWidth(3);
            bar.setArcHeight(3);
            bars.getChildren().add(bar);
        }
        return bars;
    }

    // ── Cleanup ───────────────────────────────────────────────────────────────
    @Override
    public void stop() {
        if (mediaPlayer != null) {
            mediaPlayer.stop();
            mediaPlayer.dispose();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}