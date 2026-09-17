void main() {
//    ------ Test Message ------
//    System.out.println(new Message(0, 1));
//    System.out.println(new Message(0, 1, "Console"));
//    System.out.println(new Message(2, 0, "Hello", 42));


//    ------ Test MessageQueue ------
    MessageQueue q = new MessageQueue();

    // fill it past capacity
    for (int i = 0; i < 15; i++) {
        boolean ok = q.writeMessage(new Message(0, i));
        System.out.println("write " + i + ": " + ok);
    }

    // drain it past empty
    for (int i = 0; i < 15; i++) {
        var m = q.getMessage();
        System.out.println("read: " + m);
    }
}