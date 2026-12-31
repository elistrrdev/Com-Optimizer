package dev.elistrr.optimizer;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.Date;

public final class OptimizerDebug {
    private static final String LOG_PATH = System.getProperty("com.optimizer.log");
    private static final SimpleDateFormat FMT = new SimpleDateFormat("HH:mm:ss.SSS");
    private static final Object LOCK = new Object();

    private OptimizerDebug() {
    }

    public static boolean isEnabled() {
        return LOG_PATH != null && !LOG_PATH.isEmpty();
    }

    public static void log(String message) {
        if (!isEnabled()) {
            return;
        }
        synchronized (LOCK) {
            PrintWriter out = null;
            try {
                File f = new File(LOG_PATH);
                File parent = f.getParentFile();
                if (parent != null && !parent.exists()) {
                    parent.mkdirs();
                }
                out = new PrintWriter(new FileWriter(f, true));
                out.println("[" + FMT.format(new Date()) + "] " + message);
            } catch (Throwable ignored) {
            } finally {
                if (out != null) {
                    out.close();
                }
            }
        }
    }
}