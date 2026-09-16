public class Message {
/**
 * example message:
 *  var msg = new Message(0,Kernel.kernelMessageTypes.locate.ordinal(),”Console");
 *  this.sendMessage(msg);
 */

    private int senderPid, targetPid, what;
    private Object data1, data2;
    private Object[] data;

    public Message(int targetPid, int what) {
        this.targetPid = targetPid;
        this.what = what;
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

    public String toString() {
        return "";
    }

}
