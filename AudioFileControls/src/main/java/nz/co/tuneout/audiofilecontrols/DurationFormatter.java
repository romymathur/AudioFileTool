package nz.co.tuneout.audiofilecontrols;

import javafx.util.Duration;
public class DurationFormatter {
    public static String formatDuration(Duration duration) {
        // Get the total seconds from the duration
        double totalSeconds = duration.toSeconds();

        // Calculate minutes and remaining seconds
        int minutes = (int) (totalSeconds / 60);
        int seconds = (int) (totalSeconds % 60);

        // Format as mm:ss (02d ensures leading zeros for seconds)
        return String.format("%d:%02d", minutes, seconds);
    }
}