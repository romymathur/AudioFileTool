package nz.co.tuneout.utils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class FolderUtils {
    public static final String FOLDER_DESTINATION = "audio_segments";
    public static final String FOLDER_SOURCE = "raw_audio";
    public static final String FOLDER_SIGNATURE = "signature";
    public static final String FOLDER_VALIDATED = "validated";
    public static final String FOLDER_CAPTURED = "captured";

    public static List<String> getMatchingEntries(String rootFolder, Pattern pattern, boolean includeFiles, boolean includeFolders){
        try {
            List<Path> foundPaths = Files.list(Paths.get(rootFolder))
                    .filter(path ->  (!includeFolders || Files.isDirectory(path)) && (!includeFiles || Files.isRegularFile(path)))
                    .filter(path -> pattern.matcher(path.getFileName().toString()).matches())
                    .filter(path-> !path.equals(rootFolder))
                    .toList();
            return foundPaths.stream()
                    .map(path->path.getFileName().toString())
                    .collect(Collectors.toList());
        }
        catch  (IOException e){
            e.printStackTrace();
        }
        return new ArrayList<String>();
    }

    public static int getNextNumberForPattern(String rootFolder, Pattern pattern, boolean includeFiles, boolean includeFolders){
        int lastId = 0;
        try {
            List<Path> matchingFolders = Files.list(Paths.get(rootFolder))
                    .filter(path ->  (!includeFolders || Files.isDirectory(path)) && (!includeFiles || Files.isRegularFile(path)))
                    .filter(path -> pattern.matcher(path.getFileName().toString()).matches())
                    .toList();
            for (Path folder : matchingFolders) {
                Matcher matcher = pattern.matcher(folder.getFileName().toString());
                if (matcher.matches()) {
                    int number = Integer.parseInt(matcher.group(1)); // extracts "001" → 1
                    if(number > lastId)
                        lastId = number;
                }
            }
        }catch (IOException e){
            e.printStackTrace();
        }
        return lastId+1;
    }


}
