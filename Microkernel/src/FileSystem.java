import java.util.HashMap;

public class FileSystem extends UserProcess {
    public enum FileSystemMessageType {
        setDirectory, addFile, addDirectory, removeFile, removeDirectory, list, readFile, writeFile,
        listEntry, listEnd, readReply, error
    }

    private Directory root;
    private HashMap<Integer, Directory> cwds; // pid -> current working directory

    public FileSystem() {
        super("FileSystem");
    }

    @Override
    public void run() {
        root = new Directory("/", null);
        cwds = new HashMap<>();

        while (true) {
            Message m = getMessage();

            sendError(m, "unknown filesystem request: " + m.getWhat());
            cooperate();
        }
    }

    // go through path one name at a time
    private FileSystemEntry resolve(String path, Directory cwd) {
        FileSystemEntry current = path.startsWith("/") ? root : cwd;

        for (String part : path.split("/")) {
            if (part.isEmpty() || part.equals(".")) continue; // "a//b" and "./a" mean the same as "a/b" and "a"
            if (!(current instanceof Directory dir)) return null; // can't look inside a file

            if (part.equals("..")) {
                current = dir.up();
            } else {
                current = dir.find(part);
                if (current == null) return null;
            }
        }
        return current;
    }

    // the directory a new entry would go in
    private Directory parentOf(String path, Directory cwd) {
        String trimmed = stripTrailingSlashes(path);
        int lastSlash = trimmed.lastIndexOf('/');
        String parentPath = lastSlash < 0 ? "." : trimmed.substring(0, lastSlash + 1); // keeps "/" for "/c"
        return resolve(parentPath, cwd) instanceof Directory dir ? dir : null;
    }

    private String lastName(String path) {
        String trimmed = stripTrailingSlashes(path);
        return trimmed.substring(trimmed.lastIndexOf('/') + 1);
    }

    private String stripTrailingSlashes(String path) {
        String trimmed = path;
        while (trimmed.length() > 1 && trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    private Directory cwdOf(Message m) {
        return cwds.getOrDefault(m.getSenderPid(), root);
    }

    // data[0] as a path, or sends an error and return null
    private String pathArg(Message m) {
        if (m.getData().length < 1 || !(m.getData()[0] instanceof String path)) {
            sendError(m, "request is missing its path");
            return null;
        }
        return path;
    }

    // data[1] as a byte[], or sends an error and return null
    private byte[] bytesArg(Message m) {
        if (m.getData().length < 2 || !(m.getData()[1] instanceof byte[] bytes)) {
            sendError(m, "request is missing its byte[]");
            return null;
        }
        return bytes;
    }

    private void wrongType(Message m, String action, String path, FileSystemEntry target, String expected) {
        String problem = target == null ? " does not exist" : " is not a " + expected;
        sendError(m, action + ": " + path + problem);
    }

    private void sendError(Message request, String reason) {
        sendMessage(new Message(request.getSenderPid(), FileSystemMessageType.error.ordinal(), reason));
    }
}
