package nz.co.tuneout.audiofileui.appSettings;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.prefs.Preferences;

public class AppSettings {

    private static final Preferences prefs = Preferences.userNodeForPackage(AppSettings.class);

    // --- Keys ---
    private static final String SOURCE_FOLDER        = "source_folder";

    // --- Default Values ---
    private static final String  DEFAULT_FOLDER        = "//Users//amt//data";

    // --- Getters ---
    public static String getSourceFolder() {
        return prefs.get(SOURCE_FOLDER, DEFAULT_FOLDER);
    }
    // --- Setters ---
    public static void setSourceFolder(String value) {
        prefs.put(SOURCE_FOLDER, value);
    }

    // --- Reset all settings ---
    public static void resetAll() {
        try {
            prefs.clear();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Export to XML file
    public static void exportToFile(String filePath) {
        try (OutputStream os = new FileOutputStream(filePath)) {
            prefs.exportSubtree(os);
            System.out.println("Settings saved to: " + filePath);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Import from XML file
    public static void importFromFile(String filePath) {
        try (InputStream is = new FileInputStream(filePath)) {
            Preferences.importPreferences(is);
            System.out.println("Settings loaded from: " + filePath);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}