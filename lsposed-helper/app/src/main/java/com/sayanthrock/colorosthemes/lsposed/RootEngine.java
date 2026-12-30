package com.sayanthrock.colorosthemes.lsposed;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Timeout-safe root shell runner, permission probe, execution log, and
 * ADB / Shizuku command generator. Never blocks the UI thread and enforces
 * systemless-only safety through SafetyGuard.
 */
public final class RootEngine {

    public enum AccessLevel {
        ROOT_GRANTED,
        ADB_SECURE,
        WRITE_SETTINGS,
        BASIC
    }

    public static final class Result {
        public final int exitCode;
        public final String output;
        public final boolean timedOut;
        public final boolean blocked;

        public Result(int exitCode, String output, boolean timedOut, boolean blocked) {
            this.exitCode = exitCode;
            this.output = output;
            this.timedOut = timedOut;
            this.blocked = blocked;
        }

        public boolean isOk() {
            return !blocked && !timedOut && exitCode == 0;
        }
    }

    public static final class LogEntry {
        public final String time;
        public final String title;
        public final String command;
        public final int exitCode;
        public final String output;

        LogEntry(String time, String title, String command, int exitCode, String output) {
            this.time = time;
            this.title = title;
            this.command = command;
            this.exitCode = exitCode;
            this.output = output;
        }
    }

    public interface Callback {
        void onResult(Result result);
    }

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final List<LogEntry> HISTORY = new ArrayList<>();
    private static final int MAX_HISTORY = 25;

    private static volatile boolean rootChecked = false;
    private static volatile boolean rootGranted = false;

    private static final String[] SU_BINARIES = new String[] {
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/data/adb/magisk/su",
            "su"
    };

    private RootEngine() { }

    public static boolean canWriteSettings(Context context) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.System.canWrite(context);
    }

    public static boolean hasWriteSecureSettings(Context context) {
        return context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS)
                == PackageManager.PERMISSION_GRANTED;
    }

    public static boolean isRootChecked() {
        return rootChecked;
    }

    public static boolean isRootGrantedCached() {
        return rootGranted;
    }

    public static boolean hasRootBinaryOrManager(Context context) {
        return DeviceCompatibility.hasRootManager(context) || RootPermissionManager.isRootDetected();
    }

    public static AccessLevel accessLevel(Context context) {
        if (rootGranted) return AccessLevel.ROOT_GRANTED;
        if (hasWriteSecureSettings(context)) return AccessLevel.ADB_SECURE;
        if (canWriteSettings(context)) return AccessLevel.WRITE_SETTINGS;
        return AccessLevel.BASIC;
    }

    public static String accessBadge(Context context) {
        switch (accessLevel(context)) {
            case ROOT_GRANTED: return "Root active";
            case ADB_SECURE: return "ADB / Shizuku";
            case WRITE_SETTINGS: return "Standard + Write";
            default: return "Basic (No root)";
        }
    }

    public static String findSuExecutable() {
        for (String bin : SU_BINARIES) {
            if ("su".equals(bin)) return bin;
            File f = new File(bin);
            if (f.exists() && f.canExecute()) return bin;
        }
        return "su";
    }

    public static void probeRootAsync(Callback cb) {
        EXECUTOR.execute(() -> {
            Result res = runBlocking("id -u", "Root check", 5000, true);
            rootChecked = true;
            rootGranted = res.isOk() && res.output.trim().equals("0");
            MAIN.post(() -> { if (cb != null) cb.onResult(res); });
        });
    }

    public static void runAsync(String command, String title, Callback cb) {
        runAsync(command, title, 15000, false, cb);
    }

    public static void runAsync(String command, String title, long timeoutMs, boolean skipSafety, Callback cb) {
        EXECUTOR.execute(() -> {
            Result res = runBlocking(command, title, timeoutMs, skipSafety);
            if ("Root check".equals(title) && res.isOk()) {
                rootChecked = true;
                rootGranted = res.output.contains("uid=0") || res.output.trim().equals("0");
            }
            MAIN.post(() -> { if (cb != null) cb.onResult(res); });
        });
    }

    public static Result runBlocking(String command, String title, long timeoutMs, boolean skipSafety) {
        if (!skipSafety) {
            String danger = SafetyGuard.dangerousCommandReason(command);
            if (danger != null) {
                Result r = new Result(-2, danger, false, true);
                recordHistory(title, command, r);
                return r;
            }
        }
        String su = findSuExecutable();
        Process process = null;
        StringBuilder sb = new StringBuilder();
        try {
            process = new ProcessBuilder(su, "-c", command)
                    .redirectErrorStream(true)
                    .start();
            final Process p = process;
            Thread readerThread = new Thread(() -> {
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (sb.length() < 32768) {
                            sb.append(line).append('\n');
                        }
                    }
                } catch (Exception ignored) { }
            });
            readerThread.start();
            boolean finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS);
            if (!finished) {
                process.destroyForcibly();
                readerThread.join(500);
                Result r = new Result(-1, "Command timed out after " + (timeoutMs / 1000) + "s. "
                        + "Check your root manager prompt.", true, false);
                recordHistory(title, command, r);
                return r;
            }
            readerThread.join(1000);
            int code = process.exitValue();
            String out = sb.toString().trim();
            if (out.isEmpty()) {
                out = code == 0 ? "(done — exit 0)" : "No output (exit " + code + "). Root may be denied or unavailable.";
            }
            Result r = new Result(code, out, false, false);
            recordHistory(title, command, r);
            return r;
        } catch (Exception e) {
            String msg = "Root shell unavailable: " + e.getMessage()
                    + "\nNormal on non-rooted devices. Use ADB / Shizuku commands instead.";
            Result r = new Result(-1, msg, false, false);
            recordHistory(title, command, r);
            return r;
        } finally {
            if (process != null) {
                try { process.destroy(); } catch (Exception ignored) { }
            }
        }
    }

    private static synchronized void recordHistory(String title, String command, Result result) {
        String ts = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
        HISTORY.add(0, new LogEntry(ts, title, command, result.exitCode, result.output));
        while (HISTORY.size() > MAX_HISTORY) {
            HISTORY.remove(HISTORY.size() - 1);
        }
    }

    public static synchronized List<LogEntry> getHistory() {
        return new ArrayList<>(HISTORY);
    }

    public static synchronized void clearHistory() {
        HISTORY.clear();
    }

    public static String grantSecureSettingsCmd(Context context) {
        return "adb shell pm grant " + context.getPackageName() + " android.permission.WRITE_SECURE_SETTINGS";
    }

    public static String grantWriteSettingsCmd(Context context) {
        return "adb shell appops set " + context.getPackageName() + " WRITE_SETTINGS allow";
    }

    public static String grantAllAdbScript(Context context) {
        String pkg = context.getPackageName();
        return "#!/system/bin/sh\n"
                + "# Rock ColorOS Customizer — One-time ADB / Shizuku unlock\n"
                + "# Grants official Android permissions (no root needed!)\n"
                + "adb shell appops set " + pkg + " WRITE_SETTINGS allow\n"
                + "adb shell pm grant " + pkg + " android.permission.WRITE_SECURE_SETTINGS\n"
                + "adb shell pm grant " + pkg + " android.permission.POST_NOTIFICATIONS\n";
    }

    public static String buildAdbBatchScript(Context context, BackupCodec.Snapshot snap) {
        String pkg = context.getPackageName();
        StringBuilder sb = new StringBuilder();
        sb.append("# Rock ColorOS Customizer v").append(BuildConfig.VERSION_NAME.replace("-debug", "")).append(" — ADB / Shizuku Script\n");
        sb.append("adb shell appops set ").append(pkg).append(" WRITE_SETTINGS allow\n");
        sb.append("adb shell pm grant ").append(pkg).append(" android.permission.WRITE_SECURE_SETTINGS\n");
        sb.append("adb shell settings put system font_scale ").append(String.format(Locale.US, "%.2f", snap.fontScale)).append('\n');
        sb.append("adb shell settings put system time_12_24 ").append(snap.timeFormat).append('\n');
        sb.append("adb shell settings put system battery_percentage ").append(snap.batteryPercent ? 1 : 0).append('\n');
        sb.append("adb shell settings put system status_bar_show_battery_percent ").append(snap.batteryPercent ? 1 : 0).append('\n');
        if (snap.refreshRate > 0f) {
            int hz = Math.round(snap.refreshRate);
            sb.append("adb shell settings put system peak_refresh_rate ").append(hz).append('\n');
            sb.append("adb shell settings put system min_refresh_rate ").append(hz).append('\n');
        }
        if (snap.animationScale != null && !snap.animationScale.isEmpty()) {
            sb.append("adb shell settings put global window_animation_scale ").append(snap.animationScale).append('\n');
            sb.append("adb shell settings put global transition_animation_scale ").append(snap.animationScale).append('\n');
            sb.append("adb shell settings put global animator_duration_scale ").append(snap.animationScale).append('\n');
        }
        sb.append("adb shell settings put global disable_window_blurs ").append(snap.disableBlurs ? 1 : 0).append('\n');
        sb.append("adb shell settings put secure icon_blacklist \"").append(snap.iconBlacklist).append("\"\n");
        return sb.toString();
    }
}
