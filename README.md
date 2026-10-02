# ICSI412 – Microkernel

A multi-part Java OS simulator for ICSI412 (Operating Systems). The "OS" is a small microkernel.

## Layout

| Path               | What's there                                                  |
|--------------------|---------------------------------------------------------------|
| `Microkernel/src/` | Java source (Kernel, MessageExchange, Process, etc.)          |
| `specs/`           | Assignment PDFs. The highest-numbered one is the current part |
| `notes/`           | Course lecture notes                                          |

## Running

Open the project in IntelliJ and run `Main`, or from the command line:

```sh
javac -d out Microkernel/src/*.java
java -cp out Main
```
