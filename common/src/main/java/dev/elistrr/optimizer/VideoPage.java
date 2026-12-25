package dev.elistrr.optimizer;

public enum VideoPage {
    MAIN("Video Settings"),
    DETAILS("Detail Settings"),
    QUALITY("Quality Settings"),
    PERFORMANCE("Performance Settings"),
    ANIMATIONS("Animation Settings"),
    OTHER("Other Settings"),
    SHADERS("Shaders");

    public final String title;

    VideoPage(String title) {
        this.title = title;
    }
}