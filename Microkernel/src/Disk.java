import java.io.IOException;
import java.io.RandomAccessFile;

public class Disk extends UserProcess {
    public enum DiskMessageType {
        read, write, getSize, readReply, sizeReply, error
    }

    static final int BLOCK_SIZE = 4096;
    static final int NUM_BLOCKS = 64;
    static final String FILE_NAME = "disk.img";

    public Disk() {
        super("Disk");
    }

    @Override
    public void run() {
        RandomAccessFile diskFile;
        try {
            diskFile = new RandomAccessFile(FILE_NAME, "rw");
            diskFile.setLength(NUM_BLOCKS * BLOCK_SIZE);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        while (true) {
            Message m = getMessage();
            if (m.getWhat() == DiskMessageType.read.ordinal()) {
                if (m.getData()[0] instanceof Integer) {
                    int block = (Integer) m.getData()[0];
                    if (block >= 0 && block < NUM_BLOCKS) {
                        try {
                            diskFile.seek(block * BLOCK_SIZE);
                            byte[] buff = new byte[BLOCK_SIZE];
                            diskFile.readFully(buff);
                            sendMessage(new Message(m.getSenderPid(), DiskMessageType.readReply.ordinal(), buff));
                        } catch (IOException e) {
                            sendError(m, "read failed");
                        }

                    } else {
                        sendError(m, "block out of range");
                    }
                } else {
                    sendError(m, "missing block number");
                }

            } else if (m.getWhat() == DiskMessageType.write.ordinal()) {
                if (m.getData()[0] instanceof Integer) {
                    int block = (Integer) m.getData()[0];
                    if (block >= 0 && block < NUM_BLOCKS) {
                        if (m.getData().length >= 2 && m.getData()[1] instanceof byte[]) {
                            byte[] bytes = (byte[]) m.getData()[1];
                            if (bytes.length == BLOCK_SIZE) {
                                try {
                                    diskFile.seek(block * BLOCK_SIZE);
                                    diskFile.write(bytes);
                                } catch (IOException e) {
                                    sendError(m, "write failed");
                                }
                            } else {
                                sendError(m, "byte[] is invalid block size ");
                            }
                        } else {
                            sendError(m, "missing byte[]");
                        }
                    } else {
                        sendError(m, "block " + block + " is out of range");
                    }
                } else {
                    sendError(m, "missing block number");
                }

            } else if (m.getWhat() == DiskMessageType.getSize.ordinal()) {
                sendMessage(new Message(m.getSenderPid(), DiskMessageType.sizeReply.ordinal(), NUM_BLOCKS));
            } else {
                sendError(m, "unknown request: " + m.getWhat());
            }
            cooperate();
        }
    }

    private void sendError(Message m, String reason) {
        sendMessage(new Message(m.getSenderPid(), DiskMessageType.error.ordinal(), reason));
    }
}
