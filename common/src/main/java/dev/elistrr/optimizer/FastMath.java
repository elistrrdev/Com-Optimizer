package dev.elistrr.optimizer;

public final class FastMath {
    private static final float[] SIN_TABLE = new float[65536];
    private static final float RAD_TO_INDEX = 65536.0f / (float) (Math.PI * 2.0);
    private static final int COS_OFFSET = 16384;
    private static final int MASK = 65535;

    static {
        for (int i = 0; i < 65536; i++) {
            SIN_TABLE[i] = (float) Math.sin((double) i * Math.PI * 2.0 / 65536.0);
        }
    }

    private FastMath() {
    }

    public static float sin(float value) {
        return SIN_TABLE[(int) (value * RAD_TO_INDEX) & MASK];
    }

    public static float cos(float value) {
        return SIN_TABLE[((int) (value * RAD_TO_INDEX) + COS_OFFSET) & MASK];
    }
}