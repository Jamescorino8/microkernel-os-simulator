import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

// Parent class of File and Directory
public abstract class FileSystemEntry {
    protected static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private String name;
    private Directory parent;
    private LocalDateTime created;
    private LocalDateTime modified;

    public FileSystemEntry(String name, Directory parent) {
        this.name = name;
        this.parent = parent;
        this.created = LocalDateTime.now();
        this.modified = created;
    }

    protected String getName() {
        return name;
    }

    protected Directory getParent() {
        return parent;
    }

    protected LocalDateTime getCreated() {
        return created;
    }

    protected LocalDateTime getModified() {
        return modified;
    }

    protected void touch() {
        this.modified = LocalDateTime.now();
    }

    protected abstract String describe();
}
