package dev.elistrr.optimizer.v1_7_10;

import dev.elistrr.optimizer.BlockView;

public final class PaneView implements BlockView {
    private final WorldView view;
    private final int px;
    private final int pz;
    private final Object center;

    public PaneView(Object world, int x, int y, int z) {
        this.view = new WorldView(world);
        this.px = x;
        this.pz = z;
        this.center = view.state(x, y, z);
    }

    private boolean useZ(int x, int y, int z) {
        return x != px && !center.equals(view.state(x, y, z));
    }

    @Override
    public Object block(int x, int y, int z) {
        return useZ(x, y, z) ? view.block(px, y, pz + x - px) : view.block(x, y, z);
    }

    @Override
    public int meta(int x, int y, int z) {
        return useZ(x, y, z) ? view.meta(px, y, pz + x - px) : view.meta(x, y, z);
    }

    @Override
    public Object state(int x, int y, int z) {
        return useZ(x, y, z) ? view.state(px, y, pz + x - px) : view.state(x, y, z);
    }

    @Override
    public boolean opaque(int x, int y, int z) {
        return view.opaque(x, y, z);
    }

    @Override
    public Object material(int x, int y, int z) {
        return view.material(x, y, z);
    }

    @Override
    public String biome(int x, int y, int z) {
        return view.biome(x, y, z);
    }

    @Override
    public String blockName(Object block) {
        return view.blockName(block);
    }

    @Override
    public int blockId(Object block) {
        return view.blockId(block);
    }

    @Override
    public String stateText(int x, int y, int z) {
        return view.stateText(x, y, z);
    }
}