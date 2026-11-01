import java.util.Arrays;

public class DiskTest extends UserProcess {
    public DiskTest() {
        super("DiskTest");
    }

    @Override
    public void run() {
        var locateMsg = new Message(0, Kernel.KernelMessageType.locate.ordinal(), "Disk");
        sendMessage(locateMsg);

        Message reply = getMessage();
        int diskPid = (int) reply.getData()[0];

        System.out.println(getName() + " Located Disk, pid:" + diskPid);

        sendMessage(new Message(diskPid, Disk.DiskMessageType.getSize.ordinal()));
        System.out.println(getName() + " disk size: " + getMessage().getData()[0] + " blocks");

        int[] blocks = {0, 1, 7, 63};

        // different pattern per block
        for (int block : blocks) {
            sendMessage(new Message(diskPid, Disk.DiskMessageType.write.ordinal(), block, pattern(block)));
            cooperate();
        }

        // every write is done before first read
        for (int block : blocks) {
            sendMessage(new Message(diskPid, Disk.DiskMessageType.read.ordinal(), block));
            reply = getMessage();

            if (reply.getWhat() == Disk.DiskMessageType.readReply.ordinal()) {
                boolean matches = Arrays.equals((byte[]) reply.getData()[0], pattern(block));
                System.out.println(getName() + " block " + block + (matches ? " matches" : " DOES NOT match"));
            } else {
                System.out.println(getName() + " block " + block + " error: " + reply.getData()[0]);
            }
            cooperate();
        }

        sendMessage(new Message(0, Kernel.KernelMessageType.exit.ordinal()));
    }

    private static byte[] pattern(int block) {
        byte[] data = new byte[Disk.BLOCK_SIZE];
        for (int i = 0; i < data.length; i++) {
            data[i] = (byte) (block + i);
        }
        return data;
    }
}
