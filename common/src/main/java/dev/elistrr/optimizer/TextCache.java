package dev.elistrr.optimizer;

import org.lwjgl.opengl.GL11;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class TextCache {
    public static final int ASCII_PAGE = -1;
    public static final int START_COLOR = -1;
    public static final int SHADOW = 1;
    public static final int UNICODE = 2;
    public static final int BOLD = 4;
    public static final int STRIKE = 8;
    public static final int UNDERLINE = 16;
    public static final int ITALIC = 32;
    private static final int STYLES = BOLD | STRIKE | UNDERLINE | ITALIC;
    private static final int LINE_PAGE = -2;
    private static final int NO_PAGE = -3;
    private static final int MAX_TEXTS = 2048;
    private static final int USES_TO_RECORD = 4;
    private static final float GLYPH = 7.99f;
    private static final String CODES = "0123456789abcdefklmnor";
    private static final String ASCII = "\u00c0\u00c1\u00c2\u00c8\u00ca\u00cb\u00cd\u00d3\u00d4\u00d5\u00da\u00df\u00e3\u00f5\u011f\u0130\u0131\u0152\u0153\u015e\u015f\u0174\u0175\u017e\u0207\0\0\0\0\0\0\0 !\"#$%&'()*+,-./0123456789:;<=>?@ABCDEFGHIJKLMNOPQRSTUVWXYZ[\\]^_`abcdefghijklmnopqrstuvwxyz{|}~\0\u00c7\u00fc\u00e9\u00e2\u00e4\u00e0\u00e5\u00e7\u00ea\u00eb\u00e8\u00ef\u00ee\u00ec\u00c4\u00c5\u00c9\u00e6\u00c6\u00f4\u00f6\u00f2\u00fb\u00f9\u00ff\u00d6\u00dc\u00f8\u00a3\u00d8\u00d7\u0192\u00e1\u00ed\u00f3\u00fa\u00f1\u00d1\u00aa\u00ba\u00bf\u00ae\u00ac\u00bd\u00bc\u00a1\u00ab\u00bb\u2591\u2592\u2593\u2502\u2524\u2561\u2562\u2556\u2555\u2563\u2551\u2557\u255d\u255c\u255b\u2510\u2514\u2534\u252c\u251c\u2500\u253c\u255e\u255f\u255a\u2554\u2569\u2566\u2560\u2550\u256c\u2567\u2568\u2564\u2565\u2559\u2558\u2552\u2553\u256b\u256a\u2518\u250c\u2588\u2584\u258c\u2590\u2580\u03b1\u03b2\u0393\u03c0\u03a3\u03c3\u03bc\u03c4\u03a6\u0398\u03a9\u03b4\u221e\u2205\u2208\u2229\u2261\u00b1\u2265\u2264\u2320\u2321\u00f7\u2248\u00b0\u2219\u00b7\u221a\u207f\u00b2\u25a0\0";
    private static boolean failed = false;

    public float advance;
    public int styles;
    public boolean colored;
    public int endColor;
    public int lastCode;

    private final TextFont font;
    private final int[] widths;
    private final byte[] glyphs;
    private final int[] colors;
    private final Key probe = new Key();
    private final Map<Key, Drawing> entries = new LinkedHashMap<Key, Drawing>(256, 0.75f, true) {
        private static final long serialVersionUID = 1L;

        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, Drawing> eldest) {
            if (size() <= MAX_TEXTS) {
                return false;
            }
            eldest.getValue().delete();
            return true;
        }
    };
    private float[] points = new float[64 * 16];
    private int[] pages = new int[64];
    private int[] quadColors = new int[64];
    private int quads;
    private boolean lines;
    private int penColor;

    public TextCache(TextFont font, int[] widths, byte[] glyphs, int[] colors) {
        this.font = font;
        this.widths = widths;
        this.glyphs = glyphs;
        this.colors = colors;
    }

    public boolean draw(String text, int flags, int lineHeight, float x, float y, float r, float g, float b, float a) {
        if (failed) {
            return false;
        }
        try {
            probe.set(text, text.indexOf('\u00a7') < 0 ? 0 : pack(r, g, b, a), flags);
            Drawing entry = entries.get(probe);
            if (entry == null) {
                entry = new Drawing();
                entry.random = !build(text, flags, lineHeight, x, y);
                store(entry);
                entries.put(new Key(probe), entry);
                if (entry.random) {
                    return false;
                }
                drawNow(r, g, b, a);
                return true;
            }
            if (entry.random) {
                return false;
            }
            if (entry.lists == null) {
                boolean recorded = false;
                if (++entry.uses >= USES_TO_RECORD) {
                    build(text, flags, lineHeight, 0.0f, 0.0f);
                    recorded = record(entry, r, g, b, a);
                }
                if (!recorded) {
                    build(text, flags, lineHeight, x, y);
                    drawNow(r, g, b, a);
                    return true;
                }
            }
            load(entry);
            play(entry, x, y);
            return true;
        } catch (Throwable ex) {
            failed = true;
            OptimizerDebug.log("text cache turned off: " + ex);
            return false;
        }
    }

    public void clear() {
        for (Drawing entry : entries.values()) {
            entry.delete();
        }
        entries.clear();
    }

    private static int pack(float r, float g, float b, float a) {
        return Math.round(a * 255.0f) << 24 | Math.round(r * 255.0f) << 16 | Math.round(g * 255.0f) << 8 | Math.round(b * 255.0f);
    }

    private void store(Drawing entry) {
        entry.advance = advance;
        entry.styles = styles;
        entry.colored = colored;
        entry.endColor = endColor;
        entry.lastCode = lastCode;
        entry.lines = lines;
    }

    private void load(Drawing entry) {
        advance = entry.advance;
        styles = entry.styles;
        colored = entry.colored;
        endColor = entry.endColor;
        lastCode = entry.lastCode;
    }

    private boolean build(String text, int flags, int lineHeight, float x, float y) {
        boolean shadow = (flags & SHADOW) != 0;
        boolean unicode = (flags & UNICODE) != 0;
        float step = unicode ? 0.5f : 1.0f;
        String lower = text.toLowerCase(Locale.ENGLISH);
        quads = 0;
        lines = false;
        advance = 0.0f;
        styles = flags & STYLES;
        colored = false;
        endColor = START_COLOR;
        lastCode = START_COLOR;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\u00a7' && i + 1 < text.length()) {
                int code = CODES.indexOf(lower.charAt(i + 1));
                if (code == 16) {
                    return false;
                }
                if (code < 16) {
                    styles = 0;
                    colored = true;
                    endColor = colors[(code < 0 ? 15 : code) + (shadow ? 16 : 0)];
                    lastCode = endColor;
                } else if (code == 17) {
                    styles |= BOLD;
                } else if (code == 18) {
                    styles |= STRIKE;
                } else if (code == 19) {
                    styles |= UNDERLINE;
                } else if (code == 20) {
                    styles |= ITALIC;
                } else {
                    styles = 0;
                    colored = true;
                    endColor = START_COLOR;
                }
                i++;
                continue;
            }
            int index = ASCII.indexOf(c);
            float shift = shadow && (c == 0 || index < 0 || unicode) ? step : 0.0f;
            boolean plain = index >= 0 && !unicode;
            float width = letter(c, index, plain, x - shift, y - shift);
            if ((styles & BOLD) != 0) {
                letter(c, index, plain, x + step - shift, y - shift);
                width += 1.0f;
            }
            if ((styles & STRIKE) != 0) {
                line(x, x + width, y + lineHeight / 2);
            }
            if ((styles & UNDERLINE) != 0) {
                line(x - 1.0f, x + width, y + lineHeight);
            }
            x += (int) width;
            advance += (int) width;
        }
        return true;
    }

    private float letter(char c, int index, boolean plain, float x, float y) {
        if (c == ' ') {
            return 4.0f;
        }
        float slant = (styles & ITALIC) != 0 ? 1.0f : 0.0f;
        if (plain) {
            float u = index % 16 * 8;
            float v = index / 16 * 8;
            float width = widths[index] - 0.01f;
            quad(ASCII_PAGE, x, y, width - 1.0f, slant, u / 128.0f, v / 128.0f, (u + width - 1.0f) / 128.0f, (v + GLYPH) / 128.0f);
            return widths[index];
        }
        int size = glyphs[c];
        if (size == 0) {
            return 0.0f;
        }
        float left = size >>> 4;
        float right = (size & 15) + 1;
        float u = c % 16 * 16 + left;
        float v = (c & 255) / 16 * 16;
        float width = right - left - 0.02f;
        quad(c / 256, x, y, width / 2.0f, slant, u / 256.0f, v / 256.0f, (u + width) / 256.0f, (v + 15.98f) / 256.0f);
        return (right - left) / 2.0f + 1.0f;
    }

    private int next(int page) {
        if (quads == pages.length) {
            points = Arrays.copyOf(points, points.length * 2);
            pages = Arrays.copyOf(pages, pages.length * 2);
            quadColors = Arrays.copyOf(quadColors, quadColors.length * 2);
        }
        pages[quads] = page;
        quadColors[quads] = endColor;
        return quads++ * 16;
    }

    private void quad(int page, float x, float y, float width, float slant, float u, float v, float u2, float v2) {
        int at = next(page);
        point(at, x + slant, y, u, v);
        point(at + 4, x - slant, y + GLYPH, u, v2);
        point(at + 8, x + width - slant, y + GLYPH, u2, v2);
        point(at + 12, x + width + slant, y, u2, v);
    }

    private void line(float x, float x2, float y) {
        int at = next(LINE_PAGE);
        point(at, x, y, 0.0f, 0.0f);
        point(at + 4, x2, y, 0.0f, 0.0f);
        point(at + 8, x2, y - 1.0f, 0.0f, 0.0f);
        point(at + 12, x, y - 1.0f, 0.0f, 0.0f);
        lines = true;
    }

    private void point(int at, float x, float y, float u, float v) {
        points[at] = x;
        points[at + 1] = y;
        points[at + 2] = u;
        points[at + 3] = v;
    }

    private int partEnd(int from) {
        int page = NO_PAGE;
        int end = from;
        for (; end < quads; end++) {
            if (pages[end] != LINE_PAGE && pages[end] != page) {
                if (page != NO_PAGE) {
                    break;
                }
                page = pages[end];
            }
        }
        return end;
    }

    private int partPage(int from, int end) {
        for (int i = from; i < end; i++) {
            if (pages[i] != LINE_PAGE) {
                return pages[i];
            }
        }
        return NO_PAGE;
    }

    private void drawNow(float r, float g, float b, float a) throws Throwable {
        if (lines) {
            font.optTextureOn();
        }
        for (int from = 0; from < quads; ) {
            int end = partEnd(from);
            bind(partPage(from, end));
            emit(from, end, r, g, b, a);
            from = end;
        }
    }

    private boolean record(Drawing entry, float r, float g, float b, float a) {
        int parts = 0;
        for (int from = 0; from < quads; from = partEnd(from)) {
            parts++;
        }
        if (parts == 0) {
            entry.lists = new int[0];
            entry.pages = new int[0];
            return true;
        }
        if (GL11.glGetInteger(GL11.GL_LIST_INDEX) != 0) {
            return false;
        }
        int[] lists = new int[parts];
        int[] listPages = new int[parts];
        int base = GL11.glGenLists(parts);
        if (base <= 0) {
            return false;
        }
        int from = 0;
        for (int i = 0; i < parts; i++) {
            int end = partEnd(from);
            lists[i] = base + i;
            listPages[i] = partPage(from, end);
            GL11.glNewList(lists[i], GL11.GL_COMPILE);
            emit(from, end, r, g, b, a);
            GL11.glEndList();
            from = end;
        }
        entry.lists = lists;
        entry.pages = listPages;
        return true;
    }

    private void play(Drawing entry, float x, float y) throws Throwable {
        if (entry.lists.length == 0) {
            return;
        }
        if (entry.lines) {
            font.optTextureOn();
        }
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y, 0.0f);
        for (int i = 0; i < entry.lists.length; i++) {
            bind(entry.pages[i]);
            GL11.glCallList(entry.lists[i]);
        }
        GL11.glPopMatrix();
    }

    private void bind(int page) throws Throwable {
        if (page != NO_PAGE) {
            font.optBindPage(page);
        }
    }

    private void emit(int from, int end, float r, float g, float b, float a) {
        penColor = START_COLOR;
        if (colored) {
            GL11.glColor4f(r, g, b, a);
        }
        while (from < end) {
            int stop = from;
            boolean hasLines = false;
            int lineColor = START_COLOR;
            for (; stop < end && !(hasLines && quadColors[stop] != lineColor); stop++) {
                if (pages[stop] == LINE_PAGE) {
                    hasLines = true;
                    lineColor = quadColors[stop];
                }
            }
            emitQuads(from, stop, false, r, g, b, a);
            if (hasLines) {
                GL11.glDisable(GL11.GL_TEXTURE_2D);
                emitQuads(from, stop, true, r, g, b, a);
                GL11.glEnable(GL11.GL_TEXTURE_2D);
            }
            from = stop;
        }
        if (colored) {
            GL11.glColor4f(r, g, b, a);
        }
    }

    private void emitQuads(int from, int end, boolean line, float r, float g, float b, float a) {
        GL11.glBegin(GL11.GL_QUADS);
        for (int i = from; i < end; i++) {
            if (line != (pages[i] == LINE_PAGE)) {
                continue;
            }
            if (quadColors[i] != penColor) {
                penColor = quadColors[i];
                if (penColor == START_COLOR) {
                    GL11.glColor4f(r, g, b, a);
                } else {
                    GL11.glColor4f((penColor >> 16) / 255.0f, (penColor >> 8 & 255) / 255.0f, (penColor & 255) / 255.0f, a);
                }
            }
            for (int at = i * 16; at < i * 16 + 16; at += 4) {
                if (!line) {
                    GL11.glTexCoord2f(points[at + 2], points[at + 3]);
                }
                GL11.glVertex3f(points[at], points[at + 1], 0.0f);
            }
        }
        GL11.glEnd();
    }

    private static final class Drawing {
        private float advance;
        private int styles;
        private boolean colored;
        private int endColor;
        private int lastCode;
        private boolean lines;
        private boolean random;
        private int uses = 1;
        private int[] lists;
        private int[] pages;

        private void delete() {
            if (lists != null && lists.length > 0) {
                GL11.glDeleteLists(lists[0], lists.length);
            }
            lists = null;
        }
    }

    private static final class Key {
        private String text;
        private int color;
        private int flags;

        private Key() {
        }

        private Key(Key other) {
            set(other.text, other.color, other.flags);
        }

        private void set(String text, int color, int flags) {
            this.text = text;
            this.color = color;
            this.flags = flags;
        }

        @Override
        public int hashCode() {
            return (text.hashCode() * 31 + color) * 31 + flags;
        }

        @Override
        public boolean equals(Object other) {
            if (!(other instanceof Key)) {
                return false;
            }
            Key key = (Key) other;
            return color == key.color && flags == key.flags && text.equals(key.text);
        }
    }
}