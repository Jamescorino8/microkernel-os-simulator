import java.util.ArrayList;

public class Directory extends FileSystemEntry {
    private ArrayList<FileSystemEntry> entries = new ArrayList<>(); // files and directories

    public Directory(String name, Directory parent) {
        super(name, parent);
    }

    protected ArrayList<FileSystemEntry> getEntries() {
        return entries;
    }

    protected FileSystemEntry find(String name) {
        for (FileSystemEntry entry : entries) {
            if (entry.getName().equals(name)) {
                return entry;
            }
        }
        return null;
    }
    
    protected void add(FileSystemEntry entry) {
        entries.add(entry);
        touch(); // modified date also updates when adding or removing an entry
    }

    protected void remove(FileSystemEntry entry) {
        entries.remove(entry);
        touch();
    }

    protected boolean isEmpty() {
        return entries.isEmpty();
    }

    protected Directory up() {
        return getParent() == null ? this : getParent();
    }

    @Override
    protected String describe() {
        return "DIR  " + getName()
            + "  created " + getCreated().format(DATE_FORMAT)
            + "  modified " + getModified().format(DATE_FORMAT);
    }
}
