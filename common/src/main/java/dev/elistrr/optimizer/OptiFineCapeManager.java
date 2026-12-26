package dev.elistrr.optimizer;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class OptiFineCapeManager {
    public static final Object NO_CAPE = new Object();

    private static final Set<String> REQUESTED = ConcurrentHashMap.newKeySet();
    private static final Map<String, BufferedImage> PENDING = new ConcurrentHashMap<String, BufferedImage>();
    private static final Map<String, Object> CACHE = new ConcurrentHashMap<String, Object>();

    private OptiFineCapeManager() {
    }

    public static Object getCached(String username) {
        if (username == null || username.isEmpty()) {
            return null;
        }
        return CACHE.get(username);
    }

    public static void putCached(String username, Object resourceLocation) {
        if (username == null || username.isEmpty() || resourceLocation == null) {
            return;
        }
        CACHE.put(username, resourceLocation);
    }

    public static BufferedImage pollPending(String username) {
        if (username == null || username.isEmpty()) {
            return null;
        }
        return PENDING.remove(username);
    }

    private static boolean isValidUsername(String username) {
        int len = username.length();
        if (len < 1 || len > 16) {
            return false;
        }
        for (int i = 0; i < len; i++) {
            char c = username.charAt(i);
            boolean ok = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '_';
            if (!ok) {
                return false;
            }
        }
        return true;
    }

    public static void request(final String username) {
        if (username == null || !isValidUsername(username)) {
            return;
        }
        if (!REQUESTED.add(username)) {
            return;
        }
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                BufferedImage img = fetch("http://s.optifine.net/capes/" + username + ".png");
                if (img != null) {
                    PENDING.put(username, normalizeCape(img));
                    OptimizerDebug.log("OptiFine cape loaded for " + username + " (" + img.getWidth() + "x" + img.getHeight() + ")");
                } else {
                    CACHE.put(username, NO_CAPE);
                }
            }
        }, "Com-OptiFineCape-" + username);
        t.setDaemon(true);
        t.start();
    }

    private static BufferedImage fetch(String urlStr) {
        HttpURLConnection conn = null;
        InputStream in = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setInstanceFollowRedirects(true);
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);
            conn.setRequestProperty("User-Agent", "Com-Optimizer");
            int code = conn.getResponseCode();
            if (code != 200) {
                OptimizerDebug.log("OptiFine cape miss " + urlStr + " status=" + code);
                return null;
            }
            in = conn.getInputStream();
            return ImageIO.read(in);
        } catch (Throwable ex) {
            OptimizerDebug.log("OptiFine cape err " + urlStr + " " + ex);
            return null;
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Throwable ignored) {
                }
            }
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static BufferedImage normalizeCape(BufferedImage src) {
        int imgW = 64;
        int imgH = 32;
        int srcW = src.getWidth();
        int srcH = src.getHeight();
        while (imgW < srcW || imgH < srcH) {
            imgW *= 2;
            imgH *= 2;
        }
        BufferedImage out = new BufferedImage(imgW, imgH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return out;
    }
}