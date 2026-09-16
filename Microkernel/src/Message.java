import java.util.Arrays;

public class Message {
/**
 * example message:
 *  var msg = new Message(0,Kernel.kernelMessageTypes.locate.ordinal(),”Console");
 *  this.sendMessage(msg);
 */

    private int senderPid, targetPid, what;
    private Object[] data;

    public Message(int targetPid, int what) {
        this.targetPid = targetPid;
        this.what = what;
        this.data = new Object[0];
    }

    public Message(int targetPid, int what, Object data1) {
        this.targetPid = targetPid;
        this.what = what;
        this.data = new Object[]{data1};
    }

    public Message(int targetPid, int what, Object data1, Object data2) {
        this.targetPid = targetPid;
        this.what = what;
        this.data = new Object[]{data1, data2};
    }

    protected void setSenderPid(int senderPid) {
        this.senderPid = senderPid;
    }

    protected int getSenderPid() {
        return senderPid;
    }

    protected int getTargetPid() {
        return targetPid;
    }

    protected int getWhat() {
        return what;
    }

    protected Object[] getData() {
        return data;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("Sender Pid: ").append(senderPid);
        sb.append(" Target Pid: ").append(targetPid);
        sb.append(" What: ").append(what);
        sb.append(" Data: ").append(Arrays.toString(data));
        return sb.toString();
    }
}
