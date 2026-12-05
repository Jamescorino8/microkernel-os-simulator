# Report: Cache, TLB and Quantum Experiments

James Corino

## Setup

- Default: line 8 ints; L1 64 ints (fully associative), L2 256 (2-way), L3 512 (direct mapped); TLB 2 entries;
  round-robin; quantum 100 ms.
- Timing: cache access = ceil (ints / 100) cycles; memory 200 cycles per line; TLB miss 200; each remap (context switch)
  first writes dirty lines down to the next level, then clears L1, L2, L3 and the TLB.
- Transistors: 6 per stored bit, 3 per compared bit; 32-bit addresses. Each cache line stores data (line size × 32) +
  tag (32 − log2 (line size)) + valid + dirty bits, plus replacement bits (round-robin: sets × ceil (log2 (ways)); LRU:
  lines × ceil (log2 (ways)); RANDOM: 0). Comparators = ways × tag bits. TLB entry = 24 + 24 + 1 bits, fully associative
  (entries × 24 compared bits) plus a ceil (log2 (entries))-bit pointer. Memory and the mapping table are not counted.
- Benchmarks (step = load + store): sequential and random: 1,024 ints, 2M steps. long and short: sequential over 1,024
  ints, 20M and 20k steps. big and small: random over 8,192 and 64 ints, 2M steps. "all" = all six together.

<div style="page-break-after: always;"></div>

## Transistors

0 = level removed. % vs default.

| Scenario              | Flags                                        |     L1 |     L2 |      L3 |    TLB |   TOTAL |       % |
|-----------------------|----------------------------------------------|-------:|-------:|--------:|-------:|--------:|--------:|
| default               | —                                            | 14,490 | 55,374 | 110,295 |    738 | 180,897 |       — |
| l1-direct             | l1.ways=1                                    | 13,863 | 55,374 | 110,295 |    738 | 180,270 |   −0.3% |
| l1-256                | l1.size=256                                  | 57,918 | 55,374 | 110,295 |    738 | 224,325 |  +24.0% |
| no-l2                 | l2.size=0                                    | 14,490 |      0 | 110,295 |    738 | 125,523 |  −30.6% |
| no-l3                 | l3.size=0                                    | 14,490 | 55,374 |       0 |    738 |  70,602 |  −61.0% |
| no-l2-l3              | l2.size=0 l3.size=0                          | 14,490 |      0 |       0 |    738 |  15,228 |  −91.6% |
| l3-2048               | l3.size=2048                                 | 14,490 | 55,374 | 440,919 |    738 | 511,521 | +182.8% |
| line-4                | line.size=4                                  | 16,824 | 61,812 | 122,970 |    738 | 202,344 |  +11.9% |
| line-16               | line.size=16                                 | 13,356 | 52,248 | 104,148 |    738 | 170,490 |   −5.8% |
| lru                   | policy=LRU                                   | 14,616 | 55,470 | 110,295 |    738 | 181,119 |   +0.1% |
| random-policy         | policy=RANDOM                                | 14,472 | 55,278 | 110,295 |    738 | 180,783 |   −0.1% |
| tlb-8                 | tlb.size=8                                   | 14,490 | 55,374 | 110,295 |  2,946 | 183,105 |   +1.2% |
| tlb-32                | tlb.size=32                                  | 14,490 | 55,374 | 110,295 | 11,742 | 191,901 |   +6.1% |
| q10, q500             | quantum.ms=10 / 500                          | 14,490 | 55,374 | 110,295 |    738 | 180,897 |      0% |
| bigcache (+q10, q500) | l3.size=4096                                 | 14,490 | 55,374 | 881,751 |    738 | 952,353 | +426.5% |
| candidate-b           | line.size=16 tlb.size=32 l3.size=2048        | 13,356 | 52,248 | 416,340 | 11,742 | 493,686 | +172.9% |
| candidate-c           | line.size=16 tlb.size=32 l2.size=0 l3.size=0 | 13,356 |      0 |       0 | 11,742 |  25,098 |  −86.1% |
| final (candidate-a)   | line.size=16 tlb.size=32 l2.size=0           | 13,356 |      0 | 104,148 | 11,742 | 129,246 |  −28.6% |

<div style="page-break-after: always;"></div>

## Cycles, all six together

Remaps = number of context switches during the run.

| Scenario            | Quantum (ms) |          L1 |         L2 |          L3 |        Memory |         TLB |
|---------------------|-------------:|------------:|-----------:|------------:|--------------:|------------:|
| default             |          100 |  56,040,000 | 39,667,182 |  78,422,460 | 2,562,768,000 | 592,218,800 |
| l1-direct           |          100 |  56,040,000 | 39,668,952 |  74,271,960 | 2,504,654,600 | 592,216,800 |
| l1-256              |          100 | 168,120,000 | 37,136,496 |  90,814,224 | 2,826,618,600 | 592,219,600 |
| no-l2               |          100 |  56,040,000 |          0 |  79,334,364 | 2,376,250,600 | 592,218,000 |
| no-l3               |          100 |  56,040,000 | 39,667,188 |           0 | 2,614,073,600 | 592,218,200 |
| no-l2-l3            |          100 |  56,040,000 |          0 |           0 | 2,644,477,600 | 592,217,400 |
| l3-2048             |          100 |  56,040,000 | 39,667,176 | 274,478,169 |   648,387,200 | 592,218,200 |
| line-4              |          100 |  56,040,000 | 56,184,144 | 112,004,952 | 3,671,499,800 | 592,220,800 |
| line-16             |          100 |  56,040,000 | 31,411,596 |  60,777,756 | 1,995,941,400 | 592,217,800 |
| lru                 |          100 |  56,040,000 | 39,666,996 |  78,815,538 | 2,553,744,600 | 592,218,600 |
| random-policy       |          100 |  56,040,000 | 39,670,542 |  80,440,422 | 2,511,369,400 | 592,218,400 |
| tlb-8               |          100 |  56,040,000 | 39,667,188 |  78,422,220 | 2,562,759,200 | 299,900,200 |
| tlb-32              |          100 |  56,040,000 | 39,667,200 |  78,422,280 | 2,562,755,000 |      46,000 |
| q10                 |           10 |  56,040,000 | 39,668,094 |  78,426,048 | 2,563,154,800 | 592,241,200 |
| q500                |          500 |  56,040,000 | 39,667,080 |  78,421,896 | 2,562,717,600 | 592,215,600 |
| bigcache            |          100 |  56,040,000 | 39,667,194 | 535,886,031 |   419,114,000 | 592,218,200 |
| bigcache-q10        |           10 |  56,040,000 | 39,668,058 | 535,908,786 |   428,391,000 | 592,241,000 |
| bigcache-q500       |          500 |  56,040,000 | 39,667,086 | 535,883,038 |   418,134,400 | 592,215,600 |
| candidate-b         |          100 |  56,040,000 | 31,411,602 | 212,721,705 |   645,768,800 |      43,600 |
| candidate-c         |          100 |  56,040,000 |          0 |           0 | 2,094,106,400 |      29,200 |
| final (candidate-a) |          100 |  56,040,000 |          0 |  62,823,108 | 1,810,228,600 |      26,600 |

<div style="page-break-after: always;"></div>

| Scenario            |         TOTAL |       % | Remaps |
|---------------------|--------------:|--------:|-------:|
| default             | 3,329,116,442 |       — |     46 |
| l1-direct           | 3,266,852,312 |   −1.9% |     38 |
| l1-256              | 3,714,908,920 |  +11.6% |     62 |
| no-l2               | 3,103,842,964 |   −6.8% |     41 |
| no-l3               | 3,301,998,988 |   −0.8% |     44 |
| no-l2-l3            | 3,292,735,000 |   −1.1% |     40 |
| l3-2048             | 1,610,790,745 |  −51.6% |     45 |
| line-4              | 4,487,949,696 |  +34.8% |     58 |
| line-16             | 2,736,388,552 |  −17.8% |     43 |
| lru                 | 3,320,485,734 |   −0.3% |     49 |
| random-policy       | 3,279,738,764 |   −1.5% |     51 |
| tlb-8               | 3,036,788,808 |   −8.8% |     47 |
| tlb-32              | 2,736,930,480 |  −17.8% |     47 |
| q10                 | 3,329,530,142 |  +0.01% |    277 |
| q500                | 3,329,062,176 | −0.002% |     22 |
| bigcache            | 1,642,925,425 |  −50.6% |     45 |
| bigcache-q10        | 1,652,248,844 |  −50.4% |    270 |
| bigcache-q500       | 1,641,940,124 |  −50.7% |     22 |
| candidate-b         |   945,985,707 |  −71.6% |     42 |
| candidate-c         | 2,150,175,600 |  −35.4% |     38 |
| final (candidate-a) | 1,929,118,308 |  −42.1% |     31 |

<div style="page-break-after: always;"></div>

## Cycles, each benchmark alone (totals)

Per-component cycles for each solo run are in the results CSVs. Together is close to the sum of the parts: for the
default, the six solo totals sum to 3,329.06M cycles and the all run takes 3,329.12M (+0.002%).

| Scenario            |  sequential |      random |          long |     short |           big |      small |
|---------------------|------------:|------------:|--------------:|----------:|--------------:|-----------:|
| default             | 110,050,202 | 750,962,456 | 1,100,617,546 | 1,087,784 | 1,362,336,746 |  4,005,416 |
| l1-direct           | 110,049,584 | 722,599,526 | 1,100,615,274 | 1,087,784 | 1,328,453,868 |  4,001,872 |
| l1-256              | 118,050,130 | 849,403,688 | 1,180,620,346 | 1,167,712 | 1,553,614,382 | 12,005,416 |
| no-l2               | 108,550,364 | 675,520,580 | 1,085,616,636 | 1,072,952 | 1,229,020,036 |  4,005,344 |
| no-l3               | 107,056,782 | 884,891,990 | 1,070,622,612 | 1,064,376 | 1,234,331,218 |  4,005,272 |
| no-l2-l3            | 105,561,000 | 953,770,000 | 1,055,626,600 | 1,054,200 | 1,172,709,800 |  4,005,200 |
| l3-2048             |  17,638,952 | 285,758,801 |   176,061,488 |   200,704 | 1,126,989,667 |  4,005,776 |
| line-4              | 214,537,186 | 754,284,740 | 2,145,607,402 | 2,119,768 | 1,367,272,146 |  4,010,432 |
| line-16             |  57,806,092 | 744,633,588 |   578,122,818 |   571,792 | 1,351,218,874 |  4,002,908 |
| lru                 | 110,050,202 | 739,488,756 | 1,100,617,128 | 1,087,784 | 1,365,186,330 |  4,005,416 |
| random-policy       | 111,903,308 | 720,507,976 | 1,119,191,200 | 1,112,476 | 1,323,340,066 |  4,005,416 |
| tlb-8               | 108,489,002 | 550,944,946 | 1,084,999,128 | 1,072,784 | 1,287,234,952 |  4,005,416 |
| tlb-32              | 108,489,002 | 550,938,418 | 1,084,999,546 | 1,072,784 |   987,386,576 |  4,005,416 |
| q10                 | 110,055,346 | 751,405,176 | 1,100,662,624 | 1,087,784 | 1,362,339,908 |  4,047,944 |
| q500                | 110,049,584 | 750,915,488 | 1,100,612,602 | 1,087,784 | 1,362,337,122 |  4,001,872 |
| bigcache            |  27,638,352 | 352,721,382 |   276,061,080 |   300,064 |   981,997,844 |  4,006,256 |
| bigcache-q10        |  28,050,080 | 354,221,380 |   279,921,976 |   300,064 |   985,977,338 |  4,051,400 |
| bigcache-q500       |  27,586,864 | 352,566,393 |   275,700,752 |   300,064 |   981,596,803 |  4,002,152 |
| candidate-b         |  10,013,252 |  83,967,683 |   100,198,388 |   113,252 |   747,631,970 |  4,003,088 |
| candidate-c         |  54,000,000 | 753,912,800 |   540,006,800 |   540,000 |   797,707,600 |  4,002,800 |
| final (candidate-a) |  55,494,376 | 469,266,536 |   554,999,224 |   549,376 |   844,783,052 |  4,001,024 |

<div style="page-break-after: always;"></div>

## What worked, what didn't

- Worked: L3 of 2,048 ints (−51.6% cycles, but +183% transistors); 32-entry TLB (−17.8%, +6%); 16-int lines (−17.8%,
  −6%).
- Didn't: 4-int lines (+34.8%); 256-int L1 (+11.6%, access cost rises to 3 cycles).
- Removing L2 and/or L3 saved 31–92% of transistors without adding total cycles, but random got slower without L3.
- Policy and associativity changed totals by under 2%.

## Final choice

Rule: lowest "all" cycles among configurations with fewer transistors than the default. Candidate A wins: −42.1% cycles,
−28.6% transistors, quantum 100 ms.

## Quantum cost

10 ms gave 6× the remaps of 100 ms (277 vs 46) for only +0.01% cycles (+0.57% with bigcache). The real cost of a long
quantum is responsiveness: an all run has N = 7 runnable processes (the 6 benchmarks plus Idle, which is always
runnable), and a process waits while the others take their turns, so up to about (N − 1) × quantum = 6 × quantum: 60 ms
at 10 ms, 600 ms at 100 ms, 3 s at 500 ms.

## Limitations

- Tag bits ignore index bits (spec formula).
- The real-time quantum makes runs vary by under 0.05%.
- Cycles are for the whole machine, not per process.
