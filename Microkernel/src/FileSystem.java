import java.util.HashMap;

/**
 * setDirectory, addDirectory, removeFile, removeDirectory     [path]              no reply on success
 * addFile, writeFile                                          [path, byte[]]      no reply on success
 * list                                                        [path]              reply: one listEntry per entry, then listEnd
 * readFile                                                    [path]              reply: readReply [byte[]]
 */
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

            if (m.getWhat() == FileSystemMessageType.setDirectory.ordinal()) {
                handleSetDirectory(m);
            } else if (m.getWhat() == FileSystemMessageType.addFile.ordinal()) {
                handleAddFile(m);
            } else if (m.getWhat() == FileSystemMessageType.addDirectory.ordinal()) {
                handleAddDirectory(m);
            } else if (m.getWhat() == FileSystemMessageType.removeFile.ordinal()) {
                handleRemoveFile(m);
            } else if (m.getWhat() == FileSystemMessageType.removeDirectory.ordinal()) {
                handleRemoveDirectory(m);
            } else if (m.getWhat() == FileSystemMessageType.list.ordinal()) {
                handleList(m);
            } else if (m.getWhat() == FileSystemMessageType.readFile.ordinal()) {
                handleReadFile(m);
            } else if (m.getWhat() == FileSystemMessageType.writeFile.ordinal()) {
                handleWriteFile(m);
            } else {
                sendError(m, "unknown filesystem request: " + m.getWhat());
            }
            cooperate();
        }
    }

    private void handleSetDirectory(Message m) {
        String path = pathArg(m);
        if (path == null) return;

        FileSystemEntry target = resolve(path, cwdOf(m));
        if (target instanceof Directory dir) {
            cwds.put(m.getSenderPid(), dir);
        } else {
            wrongType(m, "setDirectory", path, target, "directory");
        }
    }

    private void handleAddFile(Message m) {
        String path = pathArg(m);
        if (path == null) return;
        byte[] data = bytesArg(m);
        if (data == null) return;

        Directory parent = parentOf(path, cwdOf(m));
        String name = lastName(path);
        if (checkCanCreate(m, "addFile", path, parent, name)) {
            parent.add(new File(name, parent, data));
        }
    }

    private void handleAddDirectory(Message m) {
        String path = pathArg(m);
        if (path == null) return;

        Directory parent = parentOf(path, cwdOf(m));
        String name = lastName(path);
        if (checkCanCreate(m, "addDirectory", path, parent, name)) {
            parent.add(new Directory(name, parent));
        }
    }

    private void handleRemoveFile(Message m) {
        String path = pathArg(m);
        if (path == null) return;

        FileSystemEntry target = resolve(path, cwdOf(m));
        if (target instanceof File file) {
            file.getParent().remove(file);
        } else {
            wrongType(m, "removeFile", path, target, "file");
        }
    }

    private void handleRemoveDirectory(Message m) {
        String path = pathArg(m);
        if (path == null) return;

        FileSystemEntry target = resolve(path, cwdOf(m));
        if (!(target instanceof Directory dir)) {
            wrongType(m, "removeDirectory", path, target, "directory");
        } else if (dir == root) {
            sendError(m, "removeDirectory: cannot remove the root directory");
        } else if (!dir.isEmpty()) {
            sendError(m, "removeDirectory: " + path + " is not empty");
        } else {
            dir.getParent().remove(dir);
        }
    }

    private void handleList(Message m) {
        String path = pathArg(m);
        if (path == null) return;

        FileSystemEntry target = resolve(path, cwdOf(m));
        if (!(target instanceof Directory dir)) {
            wrongType(m, "list", path, target, "directory");
            return;
        }

        for (FileSystemEntry entry : dir.getEntries()) {
            sendMessage(new Message(m.getSenderPid(), FileSystemMessageType.listEntry.ordinal(), entry.describe()));
        }
        sendMessage(new Message(m.getSenderPid(), FileSystemMessageType.listEnd.ordinal(), dir.getEntries().size()));
    }

    private void handleReadFile(Message m) {
        String path = pathArg(m);
        if (path == null) return;

        FileSystemEntry target = resolve(path, cwdOf(m));
        if (target instanceof File file) {
            sendMessage(new Message(m.getSenderPid(), FileSystemMessageType.readReply.ordinal(), file.getData()));
        } else {
            wrongType(m, "readFile", path, target, "file");
        }
    }

    private void handleWriteFile(Message m) {
        String path = pathArg(m);
        if (path == null) return;
        byte[] data = bytesArg(m);
        if (data == null) return;

        FileSystemEntry target = resolve(path, cwdOf(m));
        if (target instanceof File file) {
            file.setData(data);
        } else {
            wrongType(m, "writeFile", path, target, "file");
        }
    }

    // checks for addFile and addDirectory
    private boolean checkCanCreate(Message m, String action, String path, Directory parent, String name) {
        if (parent == null) {
            sendError(m, action + ": parent directory of " + path + " does not exist");
        } else if (name.isEmpty() || name.equals(".") || name.equals("..") || name.equals("/")) {
            sendError(m, action + ": " + path + " is not a valid name");
        } else if (parent.find(name) != null) {
            sendError(m, action + ": " + path + " already exists");
        } else {
            return true;
        }
        return false;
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
