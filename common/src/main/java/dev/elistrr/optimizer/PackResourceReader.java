package dev.elistrr.optimizer;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

public final class PackResourceReader {
    private static final Object LOCK = new Object();
    private static List<File> activePacks = new ArrayList<File>();
    private static int generation = 0;

    private PackResourceReader() {
    }

    public static int getGeneration() {
        return generation;
    }

    private static List<File> findActivePacks(Object repo, String entryFileFieldName) {
        List<File> found = new ArrayList<File>();
        if (repo != null) {
            try {
                Method mApplied = repo.getClass().getMethod("c");
                @SuppressWarnings("unchecked")
                List<Object> entries = (List<Object>) mApplied.invoke(repo);
                if (entries != null) {
                    for (int i = entries.size() - 1; i >= 0; i--) {
                        Object entry = entries.get(i);
                        if (entry == null) {
                            continue;
                        }
                        Field fFile = entry.getClass().getDeclaredField(entryFileFieldName);
                        fFile.setAccessible(true);
                        Object f = fFile.get(entry);
                        if (f instanceof File && ((File) f).exists()) {
                            found.add((File) f);
                        }
                    }
                }
            } catch (Throwable ex) {
                OptimizerDebug.log("PackResourceReader refresh error: " + ex);
            }
        }
        return found;
    }

    private static void refresh(List<File> found) {
        synchronized (LOCK) {
            activePacks = found;
            generation++;
        }
        OptimizerDebug.log("PackResourceReader activePacks=" + found.size() + " gen=" + generation);
    }

    public static void notifyReloadIfChanged(Object repo, String entryFileFieldName) {
        List<File> found = findActivePacks(repo, entryFileFieldName);
        synchronized (LOCK) {
            if (generation > 0 && found.equals(activePacks)) {
                return;
            }
        }
        reload(found);
    }

    public static void refreshPacks(Object repo, String entryFileFieldName) {
        List<File> found = findActivePacks(repo, entryFileFieldName);
        synchronized (LOCK) {
            activePacks = found;
        }
    }

    public static void notifyReload(Object repo, String entryFileFieldName) {
        reload(findActivePacks(repo, entryFileFieldName));
    }

    private static void reload(List<File> found) {
        refresh(found);
        TextureQuality.invalidate();
        CustomColorsManager.reload();
        CustomSkyManager.reload();
        CustomGuisManager.reload();
        RandomEntitiesManager.reload();
        EmissiveTexturesManager.reload();
        NaturalTexturesManager.reload();
        CustomFontsManager.reload();
    }

    public static boolean exists(String assetPath) {
        String norm = normalize(assetPath);
        List<File> packs;
        synchronized (LOCK) {
            packs = activePacks;
        }
        for (int i = 0; i < packs.size(); i++) {
            File pack = packs.get(i);
            if (pack.isDirectory()) {
                if (new File(pack, norm).isFile()) {
                    return true;
                }
            } else if (pack.isFile()) {
                ZipFile zf = null;
                try {
                    zf = new ZipFile(pack);
                    if (zf.getEntry(norm) != null) {
                        return true;
                    }
                } catch (Throwable ignored) {
                } finally {
                    closeQuiet(zf);
                }
            }
        }
        return false;
    }

    public static byte[] readBytes(String assetPath) {
        String norm = normalize(assetPath);
        List<File> packs;
        synchronized (LOCK) {
            packs = activePacks;
        }
        for (int i = 0; i < packs.size(); i++) {
            File pack = packs.get(i);
            if (pack.isDirectory()) {
                File f = new File(pack, norm);
                if (f.isFile()) {
                    FileInputStream in = null;
                    try {
                        in = new FileInputStream(f);
                        return readAll(in);
                    } catch (Throwable ignored) {
                    } finally {
                        closeQuiet(in);
                    }
                }
            } else if (pack.isFile()) {
                ZipFile zf = null;
                InputStream in = null;
                try {
                    zf = new ZipFile(pack);
                    ZipEntry ze = zf.getEntry(norm);
                    if (ze != null) {
                        in = zf.getInputStream(ze);
                        return readAll(in);
                    }
                } catch (Throwable ignored) {
                } finally {
                    closeQuiet(in);
                    closeQuiet(zf);
                }
            }
        }
        return null;
    }

    public static Properties readProperties(String assetPath) {
        byte[] bytes = readBytes(assetPath);
        if (bytes == null) {
            return null;
        }
        Properties p = new Properties();
        try {
            p.load(new java.io.ByteArrayInputStream(bytes));
            return p;
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static BufferedImage readImage(String assetPath) {
        byte[] bytes = readBytes(assetPath);
        if (bytes == null) {
            return null;
        }
        try {
            return ImageIO.read(new java.io.ByteArrayInputStream(bytes));
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static List<String> listFiles(String prefix, String suffix) {
        String normPrefix = normalize(prefix);
        String lowerSuffix = suffix == null ? "" : suffix.toLowerCase();
        List<File> packs;
        synchronized (LOCK) {
            packs = activePacks;
        }
        Set<String> unique = new HashSet<String>();
        List<String> out = new ArrayList<String>();
        for (int i = 0; i < packs.size(); i++) {
            File pack = packs.get(i);
            if (pack.isDirectory()) {
                File dir = new File(pack, normPrefix);
                if (dir.isDirectory()) {
                    collectDir(pack, dir, lowerSuffix, unique, out);
                }
            } else if (pack.isFile()) {
                ZipFile zf = null;
                try {
                    zf = new ZipFile(pack);
                    Enumeration<? extends ZipEntry> en = zf.entries();
                    while (en.hasMoreElements()) {
                        ZipEntry ze = en.nextElement();
                        if (ze.isDirectory()) {
                            continue;
                        }
                        String name = ze.getName().replace('\\', '/');
                        if (name.startsWith(normPrefix) && (lowerSuffix.isEmpty() || name.toLowerCase().endsWith(lowerSuffix))) {
                            if (unique.add(name)) {
                                out.add(name);
                            }
                        }
                    }
                } catch (Throwable ignored) {
                } finally {
                    closeQuiet(zf);
                }
            }
        }
        Collections.sort(out);
        return out;
    }

    public static Map<String, Properties> readAllProperties(String... dirPrefixes) {
        Map<String, Properties> map = new LinkedHashMap<String, Properties>();
        for (Map.Entry<String, byte[]> e : readAll(".properties", Integer.MAX_VALUE, dirPrefixes).entrySet()) {
            try {
                Properties p = new Properties();
                p.load(new java.io.ByteArrayInputStream(e.getValue()));
                map.put(e.getKey(), p);
            } catch (Throwable ex) {
                OptimizerDebug.log("PackResourceReader bad properties " + e.getKey() + ": " + ex);
            }
        }
        return map;
    }

    public static Map<String, int[]> imageSizes(String... dirPrefixes) {
        Map<String, int[]> map = new java.util.HashMap<String, int[]>();
        for (Map.Entry<String, byte[]> e : readAll(".png", 24, dirPrefixes).entrySet()) {
            byte[] b = e.getValue();
            if (b.length >= 24) {
                java.nio.ByteBuffer buf = java.nio.ByteBuffer.wrap(b);
                map.put(e.getKey(), new int[]{buf.getInt(16), buf.getInt(20)});
            }
        }
        return map;
    }

    private static Map<String, byte[]> readAll(String suffix, int limit, String... dirPrefixes) {
        List<File> packs;
        synchronized (LOCK) {
            packs = activePacks;
        }
        Map<String, byte[]> out = new java.util.TreeMap<String, byte[]>();
        for (File pack : packs) {
            ZipFile zf = null;
            try {
                if (pack.isDirectory()) {
                    for (String prefix : dirPrefixes) {
                        File dir = new File(pack, prefix);
                        if (!dir.isDirectory()) {
                            continue;
                        }
                        List<String> names = new ArrayList<String>();
                        collectDir(pack, dir, suffix, new HashSet<String>(), names);
                        for (String name : names) {
                            if (!out.containsKey(name)) {
                                put(out, name, new FileInputStream(new File(pack, name)), limit);
                            }
                        }
                    }
                } else if (pack.isFile()) {
                    zf = new ZipFile(pack);
                    Enumeration<? extends ZipEntry> en = zf.entries();
                    while (en.hasMoreElements()) {
                        ZipEntry ze = en.nextElement();
                        String name = ze.getName().replace('\\', '/');
                        if (ze.isDirectory() || !name.toLowerCase().endsWith(suffix) || out.containsKey(name)) {
                            continue;
                        }
                        for (String prefix : dirPrefixes) {
                            if (name.startsWith(prefix)) {
                                put(out, name, zf.getInputStream(ze), limit);
                                break;
                            }
                        }
                    }
                }
            } catch (Throwable ex) {
                OptimizerDebug.log("PackResourceReader read error " + pack.getName() + ": " + ex);
            } finally {
                closeQuiet(zf);
            }
        }
        return out;
    }

    private static void put(Map<String, byte[]> out, String name, InputStream in, int limit) throws Exception {
        try {
            if (limit == Integer.MAX_VALUE) {
                out.put(name, readAll(in));
                return;
            }
            byte[] head = new byte[limit];
            int at = 0;
            int n;
            while (at < limit && (n = in.read(head, at, limit - at)) > 0) {
                at += n;
            }
            out.put(name, at == limit ? head : new byte[0]);
        } finally {
            closeQuiet(in);
        }
    }

    public static String normalize(String path) {
        String p = path.replace('\\', '/');
        while (p.startsWith("/")) {
            p = p.substring(1);
        }
        if (!p.startsWith("assets/")) {
            int colon = p.indexOf(':');
            if (colon >= 0) {
                p = "assets/" + p.substring(0, colon) + "/" + p.substring(colon + 1);
            } else {
                p = "assets/minecraft/" + p;
            }
        }
        return p;
    }

    public static String toResourcePath(String assetPath) {
        String p = assetPath.replace('\\', '/');
        if (p.startsWith("assets/minecraft/")) {
            return p.substring("assets/minecraft/".length());
        }
        return p;
    }

    private static void collectDir(File root, File dir, String lowerSuffix, Set<String> unique, List<String> out) {
        File[] children = dir.listFiles();
        if (children == null) {
            return;
        }
        String rootPath = root.getAbsolutePath().replace('\\', '/');
        if (!rootPath.endsWith("/")) {
            rootPath += "/";
        }
        for (int i = 0; i < children.length; i++) {
            File c = children[i];
            if (c.isDirectory()) {
                collectDir(root, c, lowerSuffix, unique, out);
            } else if (c.isFile()) {
                String abs = c.getAbsolutePath().replace('\\', '/');
                if (abs.startsWith(rootPath)) {
                    String rel = abs.substring(rootPath.length());
                    if (lowerSuffix.isEmpty() || rel.toLowerCase().endsWith(lowerSuffix)) {
                        if (unique.add(rel)) {
                            out.add(rel);
                        }
                    }
                }
            }
        }
    }

    private static byte[] readAll(InputStream in) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream(4096);
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) >= 0) {
            out.write(buf, 0, n);
        }
        return out.toByteArray();
    }

    private static void closeQuiet(InputStream in) {
        if (in != null) {
            try {
                in.close();
            } catch (Throwable ignored) {
            }
        }
    }

    private static void closeQuiet(ZipFile zf) {
        if (zf != null) {
            try {
                zf.close();
            } catch (Throwable ignored) {
            }
        }
    }
}