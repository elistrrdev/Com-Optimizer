package dev.elistrr.optimizer;

public interface BlockView {
    Object block(int x, int y, int z);

    Object state(int x, int y, int z);

    int meta(int x, int y, int z);

    boolean opaque(int x, int y, int z);

    Object material(int x, int y, int z);

    String biome(int x, int y, int z);

    String blockName(Object block);

    int blockId(Object block);

    String stateText(int x, int y, int z);
}