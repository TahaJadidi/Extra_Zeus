/*

 This is the source code of exteraGram for Android.

 We do not and cannot prevent the use of our code,
 but be respectful and credit the original author.

 Copyright @exteraGram, 2022-2026

 Licensed under the GNU GPL v. 3 or later, with the additional terms
 in ADDITIONAL_TERMS.md at the root of the repository.

*/

package com.exteragram.messenger.proxy;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.text.TextUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.NotificationCenter;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.utils.proxy.ProxySettings;

import java.io.Closeable;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Runs the bundled Aether binary as a loopback-only SOCKS5 proxy.
 *
 * Aether is packaged as jniLibs/arm64-v8a/libaether.so so the package manager
 * extracts it into nativeLibraryDir, where Android still allows execution.
 */
public final class AetherProxyController {

    public static final String HOST = "127.0.0.1";
    public static final int PORT = 1819;
    public static final String NOTIFICATION_REASON = "aether_proxy";

    private static final String BINARY_NAME = "libaether.so";
    private static final String READY_MARKER = "[+] socks5 server listening on";
    private static final long STARTUP_TIMEOUT_MS = 180_000L;
    private static final long POLL_INTERVAL_MS = 250L;
    private static final long STOP_WAIT_MS = 4_000L;
    private static final int LOG_TAIL_LIMIT = 4096;
    private static final int ERROR_LINE_LIMIT = 320;

    private static final Object LOCK = new Object();
    private static final List<Callback> pendingCallbacks = new ArrayList<>();

    private static Process process;
    private static boolean starting;
    private static boolean stopping;
    private static boolean ready;
    private static int generation;

    public interface Callback {
        /**
         * @param success true when the local SOCKS5 server is accepting clients
         * @param error failure detail, or null when a start was cancelled by stop()
         */
        void onResult(boolean success, String error);
    }

    private AetherProxyController() {
    }

    public static boolean isAetherSettings(ProxySettings settings) {
        return settings != null
                && settings.getType() == ProxySettings.Type.SOCKS5
                && HOST.equals(settings.getAddress())
                && settings.getPort() == PORT
                && TextUtils.isEmpty(settings.getUser())
                && TextUtils.isEmpty(settings.getPassword());
    }

    public static boolean isSupported() {
        Context context = ApplicationLoader.applicationContext;
        return context != null && getBinaryFile(context).exists();
    }

    public static boolean isStarting() {
        synchronized (LOCK) {
            return starting;
        }
    }

    public static boolean isRunning() {
        synchronized (LOCK) {
            return ready && process != null && isAlive(process);
        }
    }

    /**
     * Restarts Aether when it was the selected proxy in a previous app session.
     */
    public static void startIfConfigured() {
        Context context = ApplicationLoader.applicationContext;
        if (context == null) {
            return;
        }
        try {
            SharedPreferences preferences = context.getSharedPreferences("mainconfig", Context.MODE_PRIVATE);
            if (!preferences.getBoolean("proxy_enabled", false)) {
                return;
            }
            ProxySettings settings = ProxySettings.fromSharedPreferences(preferences);
            if (isAetherSettings(settings)) {
                start((success, error) -> {
                    if (!success) {
                        return;
                    }
                    Context ctx = ApplicationLoader.applicationContext;
                    if (ctx == null) {
                        return;
                    }
                    SharedPreferences current = ctx.getSharedPreferences("mainconfig", Context.MODE_PRIVATE);
                    ProxySettings currentSettings = ProxySettings.fromSharedPreferences(current);
                    if (current.getBoolean("proxy_enabled", false) && isAetherSettings(currentSettings)) {
                        ConnectionsManager.setProxySettings(true, currentSettings);
                        NotificationCenter.getGlobalInstance()
                                .postNotificationName(NotificationCenter.proxySettingsChanged, NOTIFICATION_REASON);
                    }
                });
            }
        } catch (Throwable t) {
            FileLog.e(t);
        }
    }

    public static void start(Callback callback) {
        final int gen;
        synchronized (LOCK) {
            if (ready && process != null && isAlive(process)) {
                postResult(callback, true, null);
                return;
            }
            if (starting) {
                if (callback != null) {
                    pendingCallbacks.add(callback);
                }
                return;
            }
            if (callback != null) {
                pendingCallbacks.add(callback);
            }
            starting = true;
            ready = false;
            process = null;
            gen = ++generation;
        }

        Thread starter = new Thread(() -> runStart(gen), "aether-start");
        starter.setDaemon(true);
        starter.start();
    }

    private static void runStart(int gen) {
        Context context = ApplicationLoader.applicationContext;
        if (context == null) {
            completeStart(gen, null, false, "Application context is not available");
            return;
        }

        long stopDeadline = SystemClock.elapsedRealtime() + STOP_WAIT_MS;
        synchronized (LOCK) {
            while (stopping && generation == gen) {
                long remaining = stopDeadline - SystemClock.elapsedRealtime();
                if (remaining <= 0) {
                    break;
                }
                try {
                    LOCK.wait(Math.min(remaining, 100L));
                } catch (InterruptedException ignored) {
                    break;
                }
            }
            if (generation != gen) {
                return;
            }
        }

        File workDir = new File(context.getFilesDir(), "aether");
        if (!workDir.exists() && !workDir.mkdirs()) {
            completeStart(gen, null, false, "Could not create Aether data directory");
            return;
        }

        File binary = getBinaryFile(context);
        if (!binary.exists()) {
            completeStart(gen, null, false, "Aether binary is not available for this device architecture");
            return;
        }

        File logFile = new File(workDir, "aether.log");
        FileOutputStream logOutput;
        try {
            logOutput = new FileOutputStream(logFile, false);
        } catch (Throwable t) {
            FileLog.e(t);
            completeStart(gen, null, false, "Could not open Aether log file");
            return;
        }

        Process launched;
        try {
            ProcessBuilder builder = new ProcessBuilder(
                    binary.getAbsolutePath(),
                    "--masque",
                    "--turbo",
                    "-4",
                    "--bind", HOST + ":" + PORT,
                    "--config", new File(workDir, "aether.toml").getAbsolutePath()
            );
            builder.directory(workDir);
            builder.redirectErrorStream(true);
            builder.environment().put("HOME", workDir.getAbsolutePath());
            builder.environment().put("TMPDIR", context.getCacheDir().getAbsolutePath());
            launched = builder.start();
        } catch (Throwable t) {
            closeQuietly(logOutput);
            FileLog.e(t);
            completeStart(gen, null, false, t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName());
            return;
        }

        try {
            launched.getOutputStream().close();
        } catch (Throwable ignore) {
        }

        LogState logState = new LogState();
        Thread logThread = startLogReader(launched.getInputStream(), logOutput, logState);

        boolean stale;
        synchronized (LOCK) {
            stale = generation != gen;
            if (!stale) {
                process = launched;
            }
        }
        if (stale) {
            destroyProcess(launched);
            return;
        }

        startExitWatcher(gen, launched, logThread);

        long deadline = SystemClock.elapsedRealtime() + STARTUP_TIMEOUT_MS;
        boolean sawReady = false;
        boolean exited = false;
        while (SystemClock.elapsedRealtime() < deadline) {
            if (logState.contains(READY_MARKER)) {
                sawReady = true;
                break;
            }
            synchronized (LOCK) {
                if (generation != gen || process != launched || !isAlive(launched)) {
                    exited = true;
                    break;
                }
            }
            try {
                Thread.sleep(POLL_INTERVAL_MS);
            } catch (InterruptedException ignored) {
                break;
            }
        }

        boolean alive;
        boolean timedOut = false;
        synchronized (LOCK) {
            if (generation != gen) {
                return;
            }
            alive = process == launched && isAlive(launched);
            if (!sawReady && !exited && alive) {
                timedOut = true;
            }
        }

        if (sawReady && alive) {
            completeStart(gen, launched, true, null);
            return;
        }

        destroyProcess(launched);
        try {
            logThread.join(500L);
        } catch (InterruptedException ignored) {
        }
        String lastLine = logState.lastLine();
        String error;
        if (timedOut) {
            error = "Timed out waiting for Aether to start";
            if (!TextUtils.isEmpty(lastLine)) {
                error = error + ": " + lastLine;
            }
        } else if (TextUtils.isEmpty(lastLine)) {
            error = "Aether exited before it became ready";
        } else {
            error = lastLine;
        }
        completeStart(gen, launched, false, error);
    }

    private static void startExitWatcher(final int gen, final Process launched, final Thread logThread) {
        Thread watcher = new Thread(() -> {
            int exitCode = -1;
            try {
                exitCode = launched.waitFor();
            } catch (InterruptedException ignored) {
            }
            try {
                logThread.join(500L);
            } catch (InterruptedException ignored) {
            }
            boolean notifyUi = false;
            synchronized (LOCK) {
                if (generation == gen && process == launched) {
                    process = null;
                    ready = false;
                    if (!starting) {
                        notifyUi = true;
                    }
                }
            }
            if (notifyUi) {
                if (exitCode != 0) {
                    FileLog.d("Aether exited with code " + exitCode);
                }
                AndroidUtilities.runOnUIThread(() -> {
                    disableProxyIfAetherEnabled();
                    NotificationCenter.getGlobalInstance()
                            .postNotificationName(NotificationCenter.proxySettingsChanged, NOTIFICATION_REASON);
                });
            }
        }, "aether-exit");
        watcher.setDaemon(true);
        watcher.start();
    }

    private static void completeStart(int gen, Process launched, boolean success, String error) {
        final boolean resultSuccess;
        final String resultError;
        final List<Callback> callbacks = new ArrayList<>();
        synchronized (LOCK) {
            if (generation != gen) {
                return;
            }
            starting = false;
            if (success) {
                if (launched == null || process != launched || !isAlive(launched)) {
                    resultSuccess = false;
                    ready = false;
                    if (process == launched) {
                        process = null;
                    }
                    resultError = error != null ? error : "Aether exited before it became ready";
                } else {
                    resultSuccess = true;
                    ready = true;
                    resultError = null;
                }
            } else {
                resultSuccess = false;
                ready = false;
                if (process == launched) {
                    process = null;
                }
                resultError = error != null ? error : "Aether failed to start";
            }
            callbacks.addAll(pendingCallbacks);
            pendingCallbacks.clear();
        }

        final boolean finalSuccess = resultSuccess;
        final String finalError = resultError;
        AndroidUtilities.runOnUIThread(() -> {
            if (!finalSuccess) {
                disableProxyIfAetherEnabled();
            }
            NotificationCenter.getGlobalInstance()
                    .postNotificationName(NotificationCenter.proxySettingsChanged, NOTIFICATION_REASON);
            for (Callback callback : callbacks) {
                callback.onResult(finalSuccess, finalError);
            }
        });
    }

    public static void stop() {
        Process toStop;
        List<Callback> callbacks = new ArrayList<>();
        synchronized (LOCK) {
            generation++;
            starting = false;
            ready = false;
            toStop = process;
            process = null;
            if (toStop != null) {
                stopping = true;
            }
            callbacks.addAll(pendingCallbacks);
            pendingCallbacks.clear();
            LOCK.notifyAll();
        }

        for (Callback callback : callbacks) {
            postResult(callback, false, null);
        }
        AndroidUtilities.runOnUIThread(() -> {
            disableProxyIfAetherEnabled();
            NotificationCenter.getGlobalInstance()
                    .postNotificationName(NotificationCenter.proxySettingsChanged, NOTIFICATION_REASON);
        });

        if (toStop == null) {
            return;
        }

        Thread stopper = new Thread(() -> {
            destroyProcess(toStop);
            for (int i = 0; i < 20 && isAlive(toStop); i++) {
                try {
                    Thread.sleep(100L);
                } catch (InterruptedException ignored) {
                    break;
                }
            }
            if (isAlive(toStop)) {
                destroyProcess(toStop);
            }
            synchronized (LOCK) {
                stopping = false;
                LOCK.notifyAll();
            }
        }, "aether-stop");
        stopper.setDaemon(true);
        stopper.start();
    }

    private static Thread startLogReader(final InputStream input, final OutputStream output, final LogState logState) {
        Thread thread = new Thread(() -> {
            byte[] buffer = new byte[4096];
            try {
                int read;
                while ((read = input.read(buffer)) != -1) {
                    output.write(buffer, 0, read);
                    output.flush();
                    logState.append(buffer, read);
                }
            } catch (Throwable ignore) {
            } finally {
                closeQuietly(input);
                closeQuietly(output);
            }
        }, "aether-log");
        thread.setDaemon(true);
        thread.start();
        return thread;
    }

    /**
     * Clears proxy_enabled only when the selected proxy is the local Aether one.
     */
    private static void disableProxyIfAetherEnabled() {
        Context context = ApplicationLoader.applicationContext;
        if (context == null) {
            return;
        }
        try {
            SharedPreferences preferences = context.getSharedPreferences("mainconfig", Context.MODE_PRIVATE);
            if (!preferences.getBoolean("proxy_enabled", false)) {
                return;
            }
            if (!isAetherSettings(ProxySettings.fromSharedPreferences(preferences))) {
                return;
            }
            preferences.edit().putBoolean("proxy_enabled", false).apply();
            ConnectionsManager.setProxySettings(false, null);
        } catch (Throwable t) {
            FileLog.e(t);
        }
    }

    private static File getBinaryFile(Context context) {
        String nativeDir = context.getApplicationInfo().nativeLibraryDir;
        if (TextUtils.isEmpty(nativeDir)) {
            return new File("/nonexistent");
        }
        return new File(nativeDir, BINARY_NAME);
    }

    private static boolean isAlive(Process p) {
        if (p == null) {
            return false;
        }
        try {
            p.exitValue();
            return false;
        } catch (IllegalThreadStateException e) {
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static void destroyProcess(Process p) {
        try {
            p.getOutputStream().close();
        } catch (Throwable ignore) {
        }
        try {
            p.destroy();
        } catch (Throwable ignore) {
        }
    }

    private static void closeQuietly(Closeable closeable) {
        if (closeable == null) {
            return;
        }
        try {
            closeable.close();
        } catch (Throwable ignore) {
        }
    }

    private static void postResult(Callback callback, boolean success, String error) {
        if (callback == null) {
            return;
        }
        AndroidUtilities.runOnUIThread(() -> callback.onResult(success, error));
    }

    private static final class LogState {
        private final StringBuilder tail = new StringBuilder();

        synchronized void append(byte[] buffer, int length) {
            tail.append(new String(buffer, 0, length, StandardCharsets.UTF_8));
            if (tail.length() > LOG_TAIL_LIMIT) {
                tail.delete(0, tail.length() - LOG_TAIL_LIMIT);
            }
        }

        synchronized boolean contains(String marker) {
            return tail.indexOf(marker) >= 0;
        }

        synchronized String lastLine() {
            String text = tail.toString().trim();
            if (text.isEmpty()) {
                return null;
            }
            int lineBreak = text.lastIndexOf('\n');
            if (lineBreak >= 0) {
                text = text.substring(lineBreak + 1);
            }
            text = text.trim();
            if (text.length() > ERROR_LINE_LIMIT) {
                text = text.substring(text.length() - ERROR_LINE_LIMIT);
            }
            return text.isEmpty() ? null : text;
        }
    }
}
