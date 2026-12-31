package dev.elistrr.optimizer;

public final class CullState {
    public static final int UNKNOWN = 0;
    public static final int ALWAYS_DRAWN = 1;
    public static final int NORMAL = 2;
    public static final int WIDE = 3;

    public int kind = UNKNOWN;
    boolean hidden;
    int blocked;
    int checks;
    long lastCheckNs;
    boolean hasFree;
    double freeX;
    double freeY;
    double freeZ;
}