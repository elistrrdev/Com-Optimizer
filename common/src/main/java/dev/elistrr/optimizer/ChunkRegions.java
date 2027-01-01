package dev.elistrr.optimizer;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.ARBCopyBuffer;
import org.lwjgl.opengl.ContextCapabilities;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GLContext;

public final class ChunkRegions {
    public static final int STRIDE = 28;
    public static final double OVERLAP = 1.00002;
    private static final int REGION_BITS = 6;
    private static final int REGION_MIDDLE_Y = 128;
    private static final int TRANSLUCENT = 3;
    private static final int MIN_VERTICES = 16384;
    private static final Map<Long, Region> REGIONS = new HashMap<Long, Region>();
    private static final List<Region> USED = new ArrayList<Region>();
    private static final FloatBuffer BASE = BufferUtils.createFloatBuffer(16);
    private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);
    private static final float[] M = new float[16];
    private static IntBuffer firsts = BufferUtils.createIntBuffer(1024);
    private static IntBuffer counts = BufferUtils.createIntBuffer(1024);
    private static boolean active;
    private static boolean failed;
    private static Chunk target;
    private static int targetLayer;

    private ChunkRegions() {
    }

    public interface Chunk {
        Slot optSlot(int layer);

        int optX();

        int optY();

        int optZ();
    }

    public interface Pointers {
        void set() throws Throwable;
    }

    public static boolean active() {
        return active;
    }

    public static boolean switchTo(boolean wanted) {
        boolean next = wanted && !failed && supported();
        if (next == active) {
            return false;
        }
        active = next;
        target = null;
        OptimizerDebug.log("chunk regions " + (next ? "on" : "off"));
        return true;
    }

    public static void fail(Throwable ex) {
        if (!failed) {
            failed = true;
            OptimizerDebug.log("chunk regions turned off: " + ex);
        }
    }

    public static void expect(Chunk chunk, int layer) {
        target = active && !failed ? chunk : null;
        targetLayer = layer;
    }

    public static boolean take(ByteBuffer data) {
        Chunk chunk = target;
        target = null;
        if (chunk == null) {
            return false;
        }
        try {
            upload(chunk, targetLayer, data);
        } catch (Throwable ex) {
            fail(ex);
        }
        return true;
    }

    public static void upload(Chunk chunk, int layer, ByteBuffer data) {
        Slot slot = chunk.optSlot(layer);
        int count = data.limit() / STRIDE;
        long key = key(chunk.optX() >> REGION_BITS, chunk.optZ() >> REGION_BITS, layer);
        if (slot.region != null && (slot.region.key != key || slot.count != count)) {
            free(slot);
        }
        if (count == 0) {
            return;
        }
        Region region = slot.region;
        if (region == null) {
            region = REGIONS.get(Long.valueOf(key));
            if (region == null) {
                region = new Region(key, chunk.optX() >> REGION_BITS << REGION_BITS, chunk.optZ() >> REGION_BITS << REGION_BITS);
                REGIONS.put(Long.valueOf(key), region);
            }
            region.place(slot, count);
        }
        move(data, count, chunk.optX() - region.x, chunk.optY() - REGION_MIDDLE_Y, chunk.optZ() - region.z);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, region.buffer);
        GL15.glBufferSubData(GL15.GL_ARRAY_BUFFER, (long) slot.first * STRIDE, data);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
    }

    public static void free(Slot slot) {
        Region region = slot.region;
        if (region == null) {
            return;
        }
        region.slots.remove(slot);
        region.filled -= slot.count;
        slot.region = null;
        slot.count = 0;
        if (region.slots.isEmpty()) {
            GL15.glDeleteBuffers(region.buffer);
            REGIONS.remove(Long.valueOf(region.key));
        }
    }

    public static void draw(List<?> chunks, int layer, double viewX, double viewY, double viewZ, Pointers pointers) throws Throwable {
        BASE.clear();
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, BASE);
        BASE.get(M).clear();
        MATRIX.clear();
        MATRIX.put(M).clear();
        GL11.glPushMatrix();
        try {
            boolean ordered = layer == TRANSLUCENT;
            Region last = null;
            for (int i = 0, n = chunks.size(); i < n; i++) {
                Slot slot = ((Chunk) chunks.get(i)).optSlot(layer);
                Region region = slot.region;
                if (region == null) {
                    continue;
                }
                if (ordered && last != null && region != last) {
                    last.draw(viewX, viewY, viewZ, pointers);
                }
                last = region;
                if (!ordered && region.ranges == 0) {
                    USED.add(region);
                }
                region.add(slot.first, slot.count);
            }
            if (ordered && last != null) {
                last.draw(viewX, viewY, viewZ, pointers);
            }
            for (int i = 0; i < USED.size(); i++) {
                USED.get(i).draw(viewX, viewY, viewZ, pointers);
            }
        } finally {
            USED.clear();
            GL11.glPopMatrix();
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        }
    }

    private static void move(ByteBuffer data, int count, int dx, int dy, int dz) {
        for (int i = 0, at = 0; i < count; i++, at += STRIDE) {
            data.putFloat(at, overlapped(data.getFloat(at), dx));
            data.putFloat(at + 4, overlapped(data.getFloat(at + 4), dy));
            data.putFloat(at + 8, overlapped(data.getFloat(at + 8), dz));
        }
    }

    private static float overlapped(float pos, int offset) {
        return (float) ((pos - 8.0) * OVERLAP + 8.0 + offset);
    }

    private static boolean supported() {
        ContextCapabilities caps = GLContext.getCapabilities();
        return caps.OpenGL15 && (caps.OpenGL31 || caps.GL_ARB_copy_buffer);
    }

    private static void copy(long from, long to, long size) {
        if (GLContext.getCapabilities().OpenGL31) {
            GL31.glCopyBufferSubData(GL31.GL_COPY_READ_BUFFER, GL15.GL_ARRAY_BUFFER, from, to, size);
        } else {
            ARBCopyBuffer.glCopyBufferSubData(ARBCopyBuffer.GL_COPY_READ_BUFFER, GL15.GL_ARRAY_BUFFER, from, to, size);
        }
    }

    private static long key(int x, int z, int layer) {
        return (x & 0xFFFFFFFL) << 32 | (z & 0xFFFFFFFL) << 4 | layer;
    }

    public static final class Slot {
        private Region region;
        private int first;
        private int count;
    }

    private static final class Region {
        final long key;
        final int x;
        final int z;
        final List<Slot> slots = new ArrayList<Slot>();
        int buffer;
        int capacity;
        int filled;
        int[] first = new int[64];
        int[] count = new int[64];
        int ranges;

        Region(long key, int x, int z) {
            this.key = key;
            this.x = x;
            this.z = z;
        }

        void place(Slot slot, int size) {
            int index = filled + size <= capacity ? gap(size) : -1;
            if (index < 0) {
                rebuild(size);
                index = slots.size();
            }
            slot.first = index == 0 ? 0 : end(slots.get(index - 1));
            slot.count = size;
            slot.region = this;
            slots.add(index, slot);
            filled += size;
        }

        private int gap(int size) {
            int n = slots.size();
            if (capacity - (n == 0 ? 0 : end(slots.get(n - 1))) >= size) {
                return n;
            }
            int at = 0;
            for (int i = 0; i < n; i++) {
                Slot next = slots.get(i);
                if (next.first - at >= size) {
                    return i;
                }
                at = end(next);
            }
            return -1;
        }

        private static int end(Slot slot) {
            return slot.first + slot.count;
        }

        private void rebuild(int extra) {
            int needed = filled + extra;
            int size = Math.max(MIN_VERTICES, needed + needed / 2);
            GL11.glGetError();
            int fresh = GL15.glGenBuffers();
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, fresh);
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, (long) size * STRIDE, GL15.GL_STATIC_DRAW);
            if (buffer != 0) {
                GL15.glBindBuffer(GL31.GL_COPY_READ_BUFFER, buffer);
                int to = 0;
                for (int i = 0; i < slots.size(); ) {
                    int from = slots.get(i).first;
                    int length = 0;
                    while (i < slots.size() && slots.get(i).first == from + length) {
                        Slot slot = slots.get(i++);
                        slot.first = to + length;
                        length += slot.count;
                    }
                    copy((long) from * STRIDE, (long) to * STRIDE, (long) length * STRIDE);
                    to += length;
                }
                GL15.glBindBuffer(GL31.GL_COPY_READ_BUFFER, 0);
                GL15.glDeleteBuffers(buffer);
            }
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
            buffer = fresh;
            capacity = size;
            int error = GL11.glGetError();
            if (error != GL11.GL_NO_ERROR) {
                throw new IllegalStateException("OpenGL error " + error + " with " + size + " vertices");
            }
        }

        void add(int from, int size) {
            if (ranges > 0 && first[ranges - 1] + count[ranges - 1] == from) {
                count[ranges - 1] += size;
                return;
            }
            if (ranges == first.length) {
                first = java.util.Arrays.copyOf(first, ranges * 2);
                count = java.util.Arrays.copyOf(count, ranges * 2);
            }
            first[ranges] = from;
            count[ranges++] = size;
        }

        void draw(double viewX, double viewY, double viewZ, Pointers pointers) throws Throwable {
            int n = ranges;
            ranges = 0;
            double tx = x - viewX;
            double ty = REGION_MIDDLE_Y - viewY;
            double tz = z - viewZ;
            for (int r = 0; r < 4; r++) {
                MATRIX.put(12 + r, (float) (M[r] * tx + M[4 + r] * ty + M[8 + r] * tz + M[12 + r]));
            }
            GL11.glLoadMatrix(MATRIX);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffer);
            pointers.set();
            if (n == 1) {
                GL11.glDrawArrays(GL11.GL_QUADS, first[0], count[0]);
                return;
            }
            if (firsts.capacity() < n) {
                firsts = BufferUtils.createIntBuffer(n * 2);
                counts = BufferUtils.createIntBuffer(n * 2);
            }
            firsts.clear();
            counts.clear();
            firsts.put(first, 0, n).flip();
            counts.put(count, 0, n).flip();
            GL14.glMultiDrawArrays(GL11.GL_QUADS, firsts, counts);
        }
    }
}