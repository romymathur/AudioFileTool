package nz.co.tuneout.audiofilecontrols;

public class SaveAudioEvent {
    private final String folderName;

    public SaveAudioEvent(String folderName){
        this.folderName = folderName;
    }
    public String getFolderName(){return folderName;}
}
