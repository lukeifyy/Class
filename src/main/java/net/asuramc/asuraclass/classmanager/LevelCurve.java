package net.asuramc.asuraclass.classmanager;

/** EXP curve: needed(L -> L+1) = round(base * L^exponent). Precomputed. */
public final class LevelCurve {
    private final int maxLevel;
    private final long[] toNext;     // index = level, valid for 1..maxLevel-1
    private final long[] cumulative; // total exp needed to reach level (index)

    public LevelCurve(int maxLevel, double base, double exponent) {
        this.maxLevel = maxLevel;
        this.toNext = new long[maxLevel + 1];
        this.cumulative = new long[maxLevel + 2];
        for (int l = 1; l < maxLevel; l++) {
            toNext[l] = Math.max(1L, Math.round(base * Math.pow(l, exponent)));
            cumulative[l + 1] = cumulative[l] + toNext[l];
        }
    }

    public int maxLevel() {
        return maxLevel;
    }

    /** EXP required to advance from this level; 0 at max level. */
    public long expToNext(int level) {
        if (level < 1 || level >= maxLevel) return 0L;
        return toNext[level];
    }

    public long totalToReach(int level) {
        if (level <= 1) return 0L;
        return cumulative[Math.min(level, maxLevel)];
    }
}
