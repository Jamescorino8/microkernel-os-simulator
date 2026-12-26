# Microkernel OS Simulator

A simulated operating system written in Java around a small microkernel. Processes are real Java threads that only talk to each other through message passing. The kernel schedules them one at a time, cooperatively, with a timed quantum, and every memory access goes through a simulated MMU with a TLB and a three-level write-back cache, all of which can be reconfigured and measured.

Built in five parts for an Operating Systems course (ICSI412). Each part builds on the one before.

## Features

**Kernel and processes**
- Microkernel with PCBs and round-robin scheduling. Only one user process runs at a time.
- Message passing through per-process inbox/outbox queues, routed by a `MessageExchange` thread.
- Cooperative time slicing: a shared timer marks the quantum as expired, and the running process yields at its next `cooperate()` call.
- Process states for waiting on an empty inbox, a full outbox, or an expired quantum. An `Idle` process keeps the CPU busy.

**Devices and file system**
- `Disk` process backed by a 64 × 4 KB block file (`disk.img`).
- `FileSystem` process with directories, files, per-process working directories, and paths that support `.` and `..`.
- `Console` process for output.

**Memory**
- Paged virtual memory: 64 pages of 256 ints, with `allocate`/`free` handled by the kernel and released on exit.
- MMU (`Hardware`) with a TLB. Each context switch installs the process's own mappings.
- L1/L2/L3 write-back caches that can be direct-mapped, set-associative, or fully associative.
- Segmentation faults: touching an unmapped address kills the process.

**Performance modeling**
- Cycle counting per component (L1, L2, L3, memory, TLB misses).
- Transistor-cost model for every cache level and the TLB.
- Hardware parameters set at launch: cache sizes and associativity, line size, replacement policy (round-robin, LRU, random), TLB size, removing cache levels, and the quantum.
- Fixed-length benchmarks (sequential vs. random, long vs. short, big vs. small memory), run alone or together.
- `ExperimentRunner` runs many configurations and writes all results to a CSV.

## Architecture

```
 user processes (threads)        Kernel (PID 0)              hardware model
 ┌──────────────┐  outbox   ┌──────────────────┐        ┌──────────────────┐
 │ FileSystem   │ ────────▶ │ MessageExchange  │        │ Hardware (MMU)   │
 │ Disk         │ ◀──────── │ routes messages  │        │   TLB            │
 │ Console      │  inbox    ├──────────────────┤ remap  │   L1 → L2 → L3   │
 │ Benchmarks   │           │ scheduler        │ ─────▶ │   MainMemory     │
 │ Idle ...     │ ── load/store ───────────────────────▶ │                  │
 └──────────────┘           └──────────────────┘        └──────────────────┘
```

## Running

Requires Java 17 or newer.

```sh
javac -d out Microkernel/src/*.java
java -cp out Main
```

`Main` with no options starts `Init`, which launches the system services and the correctness tests (file system, allocation, segfault, and concurrent memory stress).

### Benchmarks

```sh
java -cp out -Dbench=random Main          # one benchmark alone
java -cp out -Dbench=short,small Main     # several together
java -cp out -Dbench=all Main             # all six together
```

Each run prints cycles per component, transistors per component, and the number of context switches, then exits.

### Hardware options

Pass these as JVM flags (`-Dname=value`):

| Flag | Meaning | Default |
|---|---|---|
| `line.size` | ints per cache line (power of 2) | 8 |
| `l1.size`, `l2.size`, `l3.size` | cache size in ints (`0` removes L2 or L3) | 64, 256, 512 |
| `l1.ways`, `l2.ways`, `l3.ways` | ways per set (`0` = fully associative) | 0, 2, 1 |
| `tlb.size` | TLB entries | 2 |
| `policy` | `ROUND_ROBIN`, `LRU`, or `RANDOM` | `ROUND_ROBIN` |
| `quantum.ms` | scheduler quantum in milliseconds | 100 |

```sh
java -cp out -Dbench=all -Dl3.size=2048 -Dpolicy=LRU Main
```

### Experiments

```sh
java -cp out ExperimentRunner                # every configuration × every benchmark
java -cp out ExperimentRunner default lru    # only the named configurations
```

Results are written to `results/results-<timestamp>.csv`, with one log per run in `results/logs/`.

### Results

![Total cycles against transistor count for 17 cache and TLB designs. The final design uses 42% fewer cycles and 29% fewer transistors than the default.](results/microkernel-design-tradeoff.png)

[results/Report.md](results/Report.md) has the results of 21 hardware configurations: transistors per component, cycles per component and context switches with all six benchmarks running together, and total cycles for each benchmark run alone. The chosen final configuration (`-Dline.size=16 -Dtlb.size=32 -Dl2.size=0`) uses 28.6% fewer transistors and 42.1% fewer cycles than the default.

The raw data is in `results/`: `all-configurations.csv` (18 configurations × 7 runs), `candidates.csv` (combinations A–C), and `final.csv` (the final configuration). Each row has every per-component number; the columns are the ones `ExperimentRunner` writes.

### Unit tests

Each of these is a standalone class with its own `main`:

```sh
java -cp out CacheTest   # also MemoryTest, HardwareTest, TimingTest, TransistorTest
```

## Project layout

| Path | Contents |
|---|---|
| `Microkernel/src/Kernel.java`, `MessageExchange.java`, `PCB.java` | kernel, message routing, process control blocks |
| `Microkernel/src/Process.java`, `UserProcess.java` | process base classes, quantum timer, memory calls |
| `Microkernel/src/Disk.java`, `FileSystem.java`, `Directory.java`, `File.java` | devices and file system |
| `Microkernel/src/Hardware.java`, `Cache.java`, `MainMemory.java` | MMU, TLB, caches, RAM |
| `Microkernel/src/MemoryConfig.java`, `TransistorCost.java` | hardware parameters and cost model |
| `Microkernel/src/Benchmark.java`, `ExperimentRunner.java` | benchmarks and the experiment runner |
| `Microkernel/src/*Test.java` | tests |
| `results/Report.md`, `results/*.csv` | Part 5 experiment report and the result data behind it |

The assignment specifications aren't included in this repository.
