import java.util.Arrays;

public class File extends FileSystemEntry {
    private byte[] data;
    private int size; // in blocks

    public File(String name, Directory parent, byte[] data) {
        super(name, parent);
        setData(data);
    }

    protected byte[] getData() {
        return Arrays.copyOf(data, data.length);
    }

    // copy and size calculations
    protected void setData(byte[] data) {
        this.data = Arrays.copyOf(data, data.length);
        this.size = (data.length + Disk.BLOCK_SIZE - 1) / Disk.BLOCK_SIZE;
        touch();
    }

    protected int getSize() {
        return size;
    }

    @Override
    protected String describe() {
        return "FILE " + getName()
            + "  created " + getCreated().format(DATE_FORMAT)
            + "  modified " + getModified().format(DATE_FORMAT)
            + "  size " + size + " block(s)";
    }
}
