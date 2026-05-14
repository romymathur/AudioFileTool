package nz.co.tuneout.audiofilecontrols;

@FunctionalInterface
public interface SaveAudioEventListener {
    void onSaveAudioEvent(SaveAudioEvent event);
}
