package dev.elistrr.optimizer.v1_7_10;

import dev.elistrr.optimizer.ItemView;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class StackView implements ItemView {
    private static final Class<?> COMPOUND;
    private static final Class<?> LIST;
    private static final Object REGISTRY;
    private static final Method NAME;
    private static final Method ITEM;
    private static final Method ID;
    private static final Method DAMAGE;
    private static final Method MAX_DAMAGE;
    private static final java.lang.reflect.Field COUNT;
    private static final Method TAG;
    private static final Method GET;
    private static final Method TYPE;
    private static final Method STRING;
    private static final Method KEYS;
    private static final Method SHORT;
    private static final Method LIST_SIZE;
    private static final Method LIST_STRING;
    private static final Method LIST_COMPOUND;
    private static final Method LIST_TYPE;

    static {
        try {
            Class<?> adb = Class.forName("adb");
            Class<?> add = Class.forName("add");
            COMPOUND = Class.forName("dh");
            LIST = Class.forName("dq");
            REGISTRY = adb.getField("e").get(null);
            NAME = Class.forName("cw").getMethod("c", Object.class);
            ITEM = add.getMethod("b");
            ID = adb.getMethod("b", adb);
            DAMAGE = add.getMethod("k");
            MAX_DAMAGE = add.getMethod("l");
            COUNT = add.getField("b");
            TAG = add.getMethod("q");
            GET = COMPOUND.getMethod("a", String.class);
            TYPE = COMPOUND.getMethod("b", String.class);
            STRING = COMPOUND.getMethod("j", String.class);
            KEYS = COMPOUND.getMethod("c");
            SHORT = COMPOUND.getMethod("e", String.class);
            LIST_SIZE = LIST.getMethod("c");
            LIST_STRING = LIST.getMethod("f", int.class);
            LIST_COMPOUND = LIST.getMethod("b", int.class);
            LIST_TYPE = LIST.getMethod("d");
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private final Object stack;
    private final Object item;
    private final String name;

    public StackView(Object stack) throws Exception {
        this.stack = stack;
        this.item = ITEM.invoke(stack);
        String n = item == null ? "" : String.valueOf(NAME.invoke(REGISTRY, item));
        this.name = n.startsWith("minecraft:") ? n.substring(10) : n;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public int id() {
        return number(ID, null, item);
    }

    @Override
    public int damage() {
        return number(DAMAGE, stack);
    }

    @Override
    public int maxDamage() {
        return number(MAX_DAMAGE, stack);
    }

    @Override
    public int count() {
        try {
            return COUNT.getInt(stack);
        } catch (Exception ex) {
            return 1;
        }
    }

    private static int number(Method m, Object self, Object... args) {
        try {
            return ((Number) m.invoke(self, args)).intValue();
        } catch (Exception ex) {
            return 0;
        }
    }

    @Override
    public int[][] enchantments() {
        try {
            Object tag = TAG.invoke(stack);
            if (tag == null) {
                return new int[0][];
            }
            Object list = GET.invoke(tag, "ench");
            if (list == null) {
                list = GET.invoke(tag, "StoredEnchantments");
            }
            if (!LIST.isInstance(list)) {
                return new int[0][];
            }
            int[][] out = new int[number(LIST_SIZE, list)][];
            for (int i = 0; i < out.length; i++) {
                Object e = LIST_COMPOUND.invoke(list, Integer.valueOf(i));
                out[i] = new int[]{number(SHORT, e, "id"), number(SHORT, e, "lvl")};
            }
            return out;
        } catch (Exception ex) {
            return new int[0][];
        }
    }

    @Override
    public List<String> nbt(String[] path) {
        try {
            Object tag = TAG.invoke(stack);
            if (tag == null) {
                return Collections.emptyList();
            }
            List<String> out = new ArrayList<String>();
            walk(tag, path, 0, out);
            return out;
        } catch (Exception ex) {
            return Collections.emptyList();
        }
    }

    private static void walk(Object tag, String[] path, int at, List<String> out) throws Exception {
        if (at >= path.length) {
            return;
        }
        String key = path[at];
        boolean last = at == path.length - 1;
        if (COMPOUND.isInstance(tag)) {
            if ("*".equals(key)) {
                for (Object k : (java.util.Set<?>) KEYS.invoke(tag)) {
                    child(tag, String.valueOf(k), path, at, last, out);
                }
            } else {
                child(tag, key, path, at, last, out);
            }
        } else if (LIST.isInstance(tag)) {
            int size = number(LIST_SIZE, tag);
            if ("count".equals(key) && last) {
                out.add(String.valueOf(size));
                return;
            }
            int only = key.matches("\\d+") ? Integer.parseInt(key) : -1;
            for (int i = 0; i < size; i++) {
                if (only >= 0 && only != i || only < 0 && !"*".equals(key)) {
                    continue;
                }
                if (number(LIST_TYPE, tag) == 10) {
                    walk(LIST_COMPOUND.invoke(tag, Integer.valueOf(i)), path, at + 1, out);
                } else if (last) {
                    out.add(clean(String.valueOf(LIST_STRING.invoke(tag, Integer.valueOf(i))), number(LIST_TYPE, tag)));
                }
            }
        }
    }

    private static void child(Object tag, String key, String[] path, int at, boolean last, List<String> out) throws Exception {
        Object next = GET.invoke(tag, key);
        if (next == null) {
            return;
        }
        if (!last) {
            walk(next, path, at + 1, out);
            return;
        }
        int type = number(TYPE, tag, key);
        out.add(type == 8 ? (String) STRING.invoke(tag, key) : clean(String.valueOf(next), type));
    }

    private static String clean(String s, int type) {
        return type >= 1 && type <= 6 ? s.replaceAll("[bslfd]$", "") : s;
    }
}