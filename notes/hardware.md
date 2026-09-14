# Hardware and History Notes

## 9/14

### How does a computer boot up?
- There is a program/system called the BIOS (basic input-output system) that holds code that is run at startup. This code is stored in flash mmory.
- This system gets the hardware into a standard state, looks for disks, etc.

### More Detail on Interrupts
- The simplist hardware has a single interrupt bit. This is awful
- WHen the interrupt bit is set (on), the CPU stops what it is doing and jumps to a specific address in memory. This is called the interrupt vector.
- The CPU then runs the code at that address. This code is called the interrupt handler.

### Vectored Interrupts
- A better system is to have a number associated with the interrupt.
- Each device gets a number. The TRAP instruction (soft interrupt) gets (one or more) numbers. Now the OS "knows" what to do.
- The operating system has a single register that points to an array of pointers to interrupt handlers. This is called the interrupt vector table.

### How Does That Look in Practice?
- In X64, some devices (like the timer) are so old (and always exist) that they have a fixed interrupt vector.
- Other devices are connected by the PCI Express bus. Each device is assigned interrupt vector ids at bootup.

### A little more about CPU Kernal Mode
- What can the CPU do in kernal mode but not user mode?
    - Memory management functions
    - Write to interrupt vector locations
    - Disable interrupt
    - Return from interrupt service routine
    - Control I/O peripherals
    - Raw I/O access
    - Set timer value

### Computing Through the Generations
- In the 70's, languages with virtual machines (Pascal, for example) were developed.
- In the 80's, they fell out of popularity
- In the 90's/2000's, we got Java and .NET

### Generation 0 - Theory
- Charles Babbage / Ada Lovelace - mechanical computers in the 1800's
- Alan Turing - mathematician who studies theory, "bombe"
- John von Neumann - game theory, architecture, and the stored program concept

### Generation 1 (1945-1955)
- Vacuum tubes, wires, manual switches
- No operating system
- Programs were wired, so changing programs meant reconfiguring the computer
- Computers much more expensive than people, so they were used for military and scientific applications

### Generation 2 (1955-1970)
- Work done in batches. "Run the bills for this month"
- Punch cards, tape drives, printers
- Small computer (IBM 1401) to deal with I/O, "big" computer (IBM 7094) for processing


### Genereation 3 - Multiprogramming (1970-1980)
- As hardware got better (disks, more memory, faster CPUs)
- Instead of CPU being the slowest part, disk was (and is)
- Now, our CPU is sitting idle waiting for the disk
- Bid Idea - What if (with our big CPU and Memory) we ran more than one program at a time? Now er can have the CPU runnign one program while another is waiting for the disk

### New opportunities with Multiprogramming
- Multitasking
    - Execution of multiple tasks (processes)
    - Requires Context Switching
    - Cooperative or Preemptive?
- Hardware Protection
    - CPU protection
    - Memory protection
    - I/O protection

### Why Memory Protection?
- Why protect memory?
    - Program's code/data is vulnerable when it is switched out
        - Another active program can potentially corrupt it's code
    - The OS needs to protect itself from user programs
- How do we protect memory?
    - The CPU has a register that points to the base of the program's memory
    - The CPU has a register that points to the end of the program's memory
    - The CPU checks every memory access to make sure it is within those bounds

### Why I/O Protection?
- Why protect I/O?
    - I/O channels are shared
    - Access must be serialized

### 4th Generation - Personal Computing
- Hardware got cheap enough that everyone could have their own
- Traditionally, though, operating systems supported many users
- Interesting - we sort of rebooted operating systems in a sense - PCs started with operating systems much like Generation 2

### Build Your Own Computer - Kits of the 70's
- Intel started off with 8-bit 8008 (1972)
- 8-bit processor with 16-bit address gained popularity

### Early PC Operating Systems
- Mostly extends from Loader
- CP/M from DIgital Research

### The 80's - Very Fast PC Hardware Iteration
- 16/32 processors paved way to personal computers
- 16-bit processors (some have 20/24 bits address bus)
- 32-bit processors (with 32-bit address bus)
- 64-bit processors are commonplace today

