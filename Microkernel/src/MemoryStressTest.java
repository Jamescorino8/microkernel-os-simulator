// Several run at once, each re-verifying its last round's values after other processes ran, to catch lost or leaked data.
public class MemoryStressTest extends UserProcess {
    private final int tag;
    private final int pagesFirst;
    private final int pagesSecond;
    private final int rounds;

    public MemoryStressTest(String name, int tag, int pagesFirst, int pagesSecond, int rounds) {
        super(name);
        this.tag = tag;
        this.pagesFirst = pagesFirst;
        this.pagesSecond = pagesSecond;
        this.rounds = rounds;
    }

    @Override
    public void run() {
        int P = MemoryConfig.PAGE_SIZE;
        int first = allocate(pagesFirst);
        int second = allocate(pagesSecond);
        if (first == -1 || second == -1) {
            System.out.println(getName() + " FAIL: could not allocate");
            sendMessage(new Message(0, Kernel.KernelMessageType.exit.ordinal()));
            return;
        }
        int firstSize = pagesFirst * P;
        int secondSize = pagesSecond * P;
        int mismatches = 0;

        for (int round = 0; round < rounds; round++) {
            if (round > 0) {
                mismatches += verifyRegion(first, firstSize, round - 1);
                mismatches += verifyRegion(second, secondSize, round - 1);
            }
            writeRegion(first, firstSize, round);
            writeRegion(second, secondSize, round);
            if (round % 1000 == 0) {
                System.out.println(getName() + " round " + round);
            }
        }
        mismatches += verifyRegion(first, firstSize, rounds - 1);
        mismatches += verifyRegion(second, secondSize, rounds - 1);

        System.out.println(getName() + " " + rounds + " rounds, " + mismatches + " mismatches "
            + (mismatches == 0 ? "PASS" : "FAIL"));

        free(first); // exit releases second
        sendMessage(new Message(0, Kernel.KernelMessageType.exit.ordinal()));
    }

    private int expected(int vAddress, int round) {
        return tag * 1_000_000 + round * 1_000 + vAddress;
    }

    private void writeRegion(int base, int size, int round) {
        for (int i = 0; i < size; i++) {
            store(base + i, expected(base + i, round));
            if (i % 64 == 0) {
                cooperate();
            }
        }
    }

    // returns the number of mismatches
    private int verifyRegion(int base, int size, int round) {
        int bad = 0;
        for (int i = size - 1; i >= 0; i--) {
            if (load(base + i) != expected(base + i, round)) {
                bad++;
            }
            if (i % 64 == 0) {
                cooperate();
            }
        }
        return bad;
    }
}
