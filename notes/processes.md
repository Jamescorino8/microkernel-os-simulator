# Processes Notes

### Why is the processor special?
- It's not a storage mechanism, its a calculating system
- It's not much faster than the other components of the system
- It's more scarce than other resources
- There is no alternative

### An opportunity...
- It's much faster than the other components of the system
- It's more scarce than other resources
- If we dont have "enough" processors, but they are really fast, we can make use of that.

### Why do we do this?
- We want our computers to do many things, some "all at once."

### How do we do this?
- Intuitively, the operating system manages this the same way that you manage your busy lives.
- You keep track of what things you have to do, when they need to be done and what it takes to compelte them.

### More Intuition
What do you do when you are blocked on a task? You might issue a request, then wait. Do you sit idle and stare until a response? No, you take something else off your list and work on that.

### Pomodoro Technique
A method for staying focused and mentally fresh
1. Pick a task
2. Set a timer for 25 minutes
3. Work on the task until the timer rings
4. Take a short break (5 minutes)
5. Every 4 "pomodoros" take a longer break (15-30 minutes)

### Why use Pomodoro / Time Boxing?
- "To stay fresh" is for humans.
- Think about items on your to do list that never end, like reading social media. If you dont constrain those, you will sit and read forever.
- Notice that you stay focused on one thing for a while, then take a break. If you wanted to switch to something else, it would make sense to do so after the break.

### How does this relate to the operating system?
Operating systems use this concept of lists of things to do.

### Processes
- When you download a program, we save it to disk
- It will just sit there, inert. Like a closed math textbook on a desk
- Running the program means loading the program into memory, setting aside space in memory for the data and telling the processor where to start.
- Math Book : Doing Math Problems :: Program : Process

### Process -- A Program in Motion
The **process is the data structure** stored in the operating system's memory. It keeps track of all the resources that the process is using.
1. When the program ends (quit or crashed), all of those resources need to be freed.
2. The program needs easy access to resources that it allocated
3. Billing users (when applicable)
4. Showing to system administrator who is using resources

### Process Control Block (PCB)
- The PCB is the data structure in the operating system that holds all of this data. It is literally a "struct" in C.
- Possibly the most important element is the PID or Process ID. This ID is tjsut an incremented number that allows you to specify a process.

### What else is in the PCB?
- **Process State**: Can this process run? Is it running now? Is it waiting for something?
- **Process Priority**: How important is this?
- **Time Accounting**: How many seconds has this process been running?
- **User Information**: Who started it? what permissions does it have?

### PCB - Process Data
When a process is removed from the CPU, we have to save its state. This is called a __Context Switch__. 

When doing HW, you might take a note -- I am working on problem 7 on page 147.

What we save is CPU dependant, but typically the program counter and the values in the registers are saved.

### Interrupts
Remember from Computer Architecture -- an interrupt is a request/demand to the CPU to stop normal processing.

Normally, the CPU instructions one after another. But and interrupt disrupts that normal processing and causes the CPU to go do soemthing else.

### Two Types of Interrupts
1. **External or Hard Interrupts** come from outside of the CPU. One example -- when you hit "Control-ALT-Delete" on your Windows/Linux computer. AN interrupt signal travels to the CPU. These can happen at any time.
2. **Soft Interrupts** come from an instruction executed by the CPU. MIPS calls them traps. These are synchronus -- they happen when your instruction runs.

### Pomodoro
Operating systems perform a similar loop:
1. Remove the current process from the CPU
2. Find the next process to run
3. Put that process on the CPU
4. Set a timer
5. Start the CPU running

### Remove the current process from the CPU
How does this work?

When the intrrupt happens, the CPU switches to the "supervisor mode". It jumps to a specific address in memory.

The stack pointer for user mode is different from supervisor mode. The stack has a pointer to the PCB.

In supervisor mode, we run multiple STORE instructions to copy the registers into the PCB structure.

### That seems slow...
- Your computer runs billions of instructoions / second.
- If you have 20 registers, 20 moves -> memory and 20 moves -> registers is roughly 40 instructions.
- You can switch processes a hundred times a second and never notice.

### We mentioned Two Types of Interrupts
Hard interrupts are used by devices, including the timer

Soft interrupts are caised by your program

More importantly, whenever aprogram wants to call an operating system function like open() or close(), it does so by using a trap.

### How?
The details are both hardware and operating system specific.

For example in 64-Bit linux:
- Arguments 1-6 are put into specific registers: RD1, RSI, RDX, R10, R8, R9
- Which kernal call is placed in RAX
- SYSCALL is used to cause the trap

### Pre-Emptive Vs Cooperative
Usinga timer to decide how long a process has to run is called pre-emptive multitasking; the operating system can pre-empt the program.

### Process Conclusion
A process is a program in the state of execution

The PCB is a data structure inside of the OS that tracks the resources that the program is using

The process uses interrupts (hard and soft) to move processes between the CPU and the PCBs