package nz.co.tuneout.utils;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public class FolderInfo {
    private final String filePath;
    private static final ObjectMapper mapper = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT); // pretty print
    private Map<String, Object> data = new HashMap<>();
    public static final String KEY_LAST_FILE = "last_file";
    public static final String INFO_FILE_NAME = "info.txt";
    public FolderInfo(String filePath) {
        this.filePath = filePath;
    }
    // --- Load from file ---
    public void load() {
        Path path = Paths.get(filePath);
        if (Files.exists(path)) {
            try {
                data = mapper.readValue(path.toFile(),
                        new TypeReference<Map<String, Object>>() {});
                System.out.println("Loaded from: " + filePath);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    // --- Save to file ---
    public void save() {
        try {
            Files.createDirectories(Paths.get(filePath).getParent());
            mapper.writeValue(new File(filePath), data);
            System.out.println("Saved to: " + filePath);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // --- Write key-value pairs ---
    public void set(String key, Object value) {
        data.put(key, value);
    }

    // --- Read key-value pairs ---
    public String  getString (String key, String  defaultValue) {
        return data.containsKey(key) ? (String)  data.get(key) : defaultValue;
    }

    public int     getInt    (String key, int     defaultValue) {
        return data.containsKey(key) ? (Integer) data.get(key) : defaultValue;
    }

    public double  getDouble (String key, double  defaultValue) {
        Object val = data.get(key);
        if (val == null)            return defaultValue;
        if (val instanceof Integer) return ((Integer) val).doubleValue();
        if (val instanceof Double)  return (Double)  val;
        return defaultValue;
    }

    public boolean getBoolean(String key, boolean defaultValue) {
        return data.containsKey(key) ? (Boolean) data.get(key) : defaultValue;
    }

    // --- Remove a key ---
    public void remove(String key) {
        data.remove(key);
    }

    // --- Clear all ---
    public void clear() {
        data.clear();
    }
}