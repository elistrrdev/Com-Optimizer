package dev.elistrr.optimizer.v1_7_10;

import dev.elistrr.optimizer.AtlasTiles;
import dev.elistrr.optimizer.CitManager;
import dev.elistrr.optimizer.OptimizerDebug;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Map;

public final class ItemIcons {
    private static final Method SPRITE_NUMBER;
    private static final Method ITEM;
    private static final Method MULTI_PASS;
    private static final Method ICON_NAME;
    private static Map<String, Object> icons = Collections.emptyMap();
    private static boolean errorLogged;

    static {
        try {
            Class<?> add = Class.forName("add");
            SPRITE_NUMBER = add.getMethod("d");
            ITEM = add.getMethod("b");
            MULTI_PASS = Class.forName("adb").getMethod("b");
            ICON_NAME = Class.forName("rf").getMethod("g");
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private ItemIcons() {
    }

    public static void setIcons(Map<String, Object> next) {
        icons = next;
    }

    public static Object replacement(Object stack, Object icon) {
        if (!CitManager.active() || stack == null || icon == null) {
            return null;
        }
        try {
            if (((Integer) SPRITE_NUMBER.invoke(stack)).intValue() != 1 || ((Boolean) MULTI_PASS.invoke(ITEM.invoke(stack))).booleanValue()) {
                return null;
            }
            String name = (String) ICON_NAME.invoke(icon);
            if (AtlasTiles.isExtra(name)) {
                return null;
            }
            StackView view = new StackView(stack);
            if (!CitManager.mayMatch(view.name(), view.id())) {
                return null;
            }
            CitManager.Rule rule = CitManager.find(view);
            String texture = rule == null ? null : rule.textureFor(name);
            return texture == null ? null : icons.get(texture);
        } catch (Throwable ex) {
            if (!errorLogged) {
                errorLogged = true;
                OptimizerDebug.log("Custom items error: " + ex);
            }
            return null;
        }
    }
}