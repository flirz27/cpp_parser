package parser.model;

import java.io.File;

public class Document {
    private File file;
    private boolean modified;
    private String title;

    public Document() {
        this.file = null;
        this.modified = false;
        this.title = "Без имени";
    }

    public File getFile() { return file; }
    public void setFile(File file) {
        this.file = file;
        this.title = file != null ? file.getName() : "Без имени";
    }

    public boolean isModified() { return modified; }
    public void setModified(boolean modified) { this.modified = modified; }

    public String getTitle() { return title; }
}