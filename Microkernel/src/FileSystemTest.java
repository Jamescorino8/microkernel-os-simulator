import java.nio.charset.StandardCharsets;

public class FileSystemTest extends UserProcess {
    private String home;
    private int fsPid;

    public FileSystemTest(String name, String home) {
        super(name);
        this.home = home;
    }

    @Override
    public void run() {
        var locateMsg = new Message(0, Kernel.KernelMessageType.locate.ordinal(), "FileSystem");
        sendMessage(locateMsg);

        Message reply = getMessage();
        fsPid = (int) reply.getData()[0];

        System.out.println(getName() + " Located FileSystem, pid:" + fsPid);

        // builds /home/whoami.txt, /home/notes.txt, /home/docs/todo.txt
        request(FileSystem.FileSystemMessageType.addDirectory, "/" + home);
        request(FileSystem.FileSystemMessageType.setDirectory, "/" + home);
        request(FileSystem.FileSystemMessageType.addFile, "whoami.txt", bytes(getName()));
        request(FileSystem.FileSystemMessageType.addDirectory, "docs");
        request(FileSystem.FileSystemMessageType.addFile, "notes.txt", bytes("first draft"));
        request(FileSystem.FileSystemMessageType.addFile, "docs/todo.txt", bytes("finish part 3"));
        list(".");
        list("docs");

        System.out.println(getName() + " notes.txt before: " + readFile("notes.txt"));
        request(FileSystem.FileSystemMessageType.writeFile, "notes.txt", bytes("second draft"));
        System.out.println(getName() + " notes.txt after: " + readFile("notes.txt"));

        request(FileSystem.FileSystemMessageType.setDirectory, "docs");
        System.out.println(getName() + " ../notes.txt from docs: " + readFile("../notes.txt"));
        System.out.println(getName() + " ./todo.txt from docs: " + readFile("./todo.txt"));
        System.out.println(getName() + " /" + home + "/docs/todo.txt: " + readFile("/" + home + "/docs/todo.txt"));
        request(FileSystem.FileSystemMessageType.setDirectory, "..");

        request(FileSystem.FileSystemMessageType.removeFile, "docs/todo.txt");
        request(FileSystem.FileSystemMessageType.removeDirectory, "docs");
        request(FileSystem.FileSystemMessageType.removeFile, "notes.txt");
        list(".");

        System.out.println(getName() + " cwd check, whoami.txt says: " + readFile("whoami.txt"));

        sendMessage(new Message(0, Kernel.KernelMessageType.exit.ordinal()));
    }

    // for requests that only reply on error
    private void request(FileSystem.FileSystemMessageType type, String path) {
        sendMessage(new Message(fsPid, type.ordinal(), path));
        cooperate();
    }

    private void request(FileSystem.FileSystemMessageType type, String path, byte[] data) {
        sendMessage(new Message(fsPid, type.ordinal(), path, data));
        cooperate();
    }

    // prints entries until listEnd
    private void list(String path) {
        sendMessage(new Message(fsPid, FileSystem.FileSystemMessageType.list.ordinal(), path));
        System.out.println(getName() + " List " + path + ":");
        while (true) {
            Message reply = getMessage();
            if (reply.getWhat() == FileSystem.FileSystemMessageType.listEntry.ordinal()) {
                System.out.println(getName() + "    " + reply.getData()[0]);
            } else if (reply.getWhat() == FileSystem.FileSystemMessageType.listEnd.ordinal()) {
                System.out.println(getName() + "    (" + reply.getData()[0] + " entries)");
                return;
            } else {
                System.out.println(getName() + " error: " + reply.getData()[0]);
            }
        }
    }

    private String readFile(String path) {
        sendMessage(new Message(fsPid, FileSystem.FileSystemMessageType.readFile.ordinal(), path));
        Message reply = getMessage();
        if (reply.getWhat() == FileSystem.FileSystemMessageType.readReply.ordinal()) {
            return new String((byte[]) reply.getData()[0], StandardCharsets.UTF_8);
        }
        return "error: " + reply.getData()[0];
    }

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }
}
