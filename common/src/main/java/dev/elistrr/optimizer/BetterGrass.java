package dev.elistrr.optimizer;

public final class BetterGrass {
    private BetterGrass() {
    }

    public static boolean isOverlay(String tile) {
        return "grass_side_overlay".equals(tile);
    }

    public static boolean isSide(String tile) {
        return topFor(tile) != null;
    }

    public static String topFor(String tile) {
        if ("grass_side".equals(tile)) {
            return "grass_top";
        }
        if ("grass_side_snowed".equals(tile)) {
            return "snow";
        }
        if ("mycelium_side".equals(tile)) {
            return "mycelium_top";
        }
        if ("dirt_podzol_side".equals(tile)) {
            return "dirt_podzol_top";
        }
        return null;
    }

    public static boolean applies(String tile, BlockView view, int x, int y, int z, int face) {
        int mode = OptimizerConfig.get().betterGrass;
        if (mode == 0 || face < 2) {
            return false;
        }
        if (mode == 1) {
            return true;
        }
        int nx = x + (face == 4 ? -1 : face == 5 ? 1 : 0);
        int nz = z + (face == 2 ? -1 : face == 3 ? 1 : 0);
        if ("grass_side_snowed".equals(tile)) {
            String name = view.blockName(view.block(nx, y, nz));
            return "snow_layer".equals(name) || "snow".equals(name);
        }
        return view.state(nx, y - 1, nz) != null && view.state(nx, y - 1, nz).equals(view.state(x, y, z))
            || view.block(nx, y - 1, nz) == view.block(x, y, z) && !"dirt".equals(view.blockName(view.block(x, y, z)));
    }
}