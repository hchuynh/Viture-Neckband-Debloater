package com.hoanghuynh.vndhome;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Handler;
import android.os.Looper;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Over-the-air updates from the project's GitHub releases. Nothing else is contacted.
 *
 * Checking reads one public JSON document (the latest release); nothing about the device is sent.
 * When a newer version is found, its VNDHome-x.y.z.apk (about 65 KB) is downloaded in the background and
 * checked before it is ever offered: same package, newer version, signed with the same certificate as the
 * installed app. A file that fails is deleted. Installing then hands the checked file to Android's own
 * installer, which asks for confirmation and repeats the signature check itself.
 * Automatic checks run at most once a day, and only when the person switched them on.
 */
final class Updater {
    static final String API = "https://api.github.com/repos/hchuynh/Viture-Neckband-Debloater/releases/latest";
    static final long DAY = 24L * 3600 * 1000;
    static final String ASSET = "VNDHome-[0-9][0-9.]*\\.apk";   // the release file the updater downloads

    interface Result { void done(String latest, String apkUrl, String error); }
    interface Progress { void step(String message, boolean failed); }

    private final Context c;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final SharedPreferences sp;

    Updater(Context c) { this.c = c.getApplicationContext(); sp = c.getSharedPreferences("updates", Context.MODE_PRIVATE); }

    boolean autoCheck() { return Prefs.getInt(c, Prefs.UPDATE_CHECK, 0) == 1; }
    String skipped() { return sp.getString("skip", ""); }
    void skip(String version) { sp.edit().putString("skip", version).apply(); }
    String latestKnown() { return sp.getString("latest", ""); }
    String apkKnown() { return sp.getString("apk", ""); }
    boolean dueForCheck() { return System.currentTimeMillis() - sp.getLong("checked", 0) > DAY; }

    static String installed(Context c) {
        try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; } catch (Exception e) { return "0"; }
    }

    /** True if a is a newer version than b ("1.10.0" > "1.9.2"). */
    static boolean newer(String a, String b) {
        String[] x = a.replaceAll("[^0-9.]", "").split("\\."), y = b.replaceAll("[^0-9.]", "").split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int p = i < x.length && !x[i].isEmpty() ? Integer.parseInt(x[i]) : 0;
            int q = i < y.length && !y[i].isEmpty() ? Integer.parseInt(y[i]) : 0;
            if (p != q) return p > q;
        }
        return false;
    }

    /** A newer version is known and was not skipped. */
    boolean updateAvailable() {
        String l = latestKnown();
        return !l.isEmpty() && newer(l, installed(c)) && !apkKnown().isEmpty();
    }

    boolean shouldPrompt() { return updateAvailable() && !latestKnown().equals(skipped()); }

    private File file() { return new File(c.getCacheDir(), "update.apk"); }

    /** The newest known version is downloaded, checked and waiting to be installed. */
    boolean ready() { return updateAvailable() && file().isFile() && latestKnown().equals(sp.getString("ready", "")); }

    /** Drops a downloaded file that is no longer newer than the installed app (after an update, or a skip). */
    void cleanUp() {
        if (!ready() || latestKnown().equals(skipped())) { file().delete(); sp.edit().remove("ready").apply(); }
    }

    /**
     * Why a downloaded file must not be installed, or null when it is fine: it must be this app,
     * a newer build, and signed with the installed app's certificate.
     */
    static String rejectReason(String ourPkg, String apkPkg, long ourCode, long apkCode, String ourCert, String apkCert) {
        if (apkPkg == null) return "not an app package";
        if (!apkPkg.equals(ourPkg)) return "a different app";
        if (apkCode <= ourCode) return "not newer than the installed version";
        if (ourCert == null || apkCert == null || !ourCert.equals(apkCert)) return "signed by someone else";
        return null;
    }

    /** SHA-256 of the first signing certificate, as lowercase hex. */
    static String certSha256(PackageInfo p) {
        try {
            Signature[] sig = p.signingInfo != null ? p.signingInfo.getApkContentsSigners() : p.signatures;
            if (sig == null || sig.length == 0) return null;
            byte[] d = MessageDigest.getInstance("SHA-256").digest(sig[0].toByteArray());
            StringBuilder b = new StringBuilder();
            for (byte x : d) b.append(String.format("%02x", x & 0xff));
            return b.toString();
        } catch (Exception e) { return null; }
    }

    @SuppressWarnings("deprecation")
    private String verify(File f) {
        PackageManager pm = c.getPackageManager();
        int flags = PackageManager.GET_SIGNING_CERTIFICATES | PackageManager.GET_SIGNATURES;
        try {
            PackageInfo ours = pm.getPackageInfo(c.getPackageName(), flags);
            PackageInfo apk = pm.getPackageArchiveInfo(f.getPath(), flags);
            if (apk == null) return "not an app package";
            return rejectReason(ours.packageName, apk.packageName, ours.getLongVersionCode(), apk.getLongVersionCode(),
                certSha256(ours), certSha256(apk));
        } catch (Exception e) { return "could not be read"; }
    }

    /**
     * Downloads the newest known version in the background and checks it. Calls back on the main thread
     * with null when the file is ready, or with the reason it is not.
     */
    void prefetch(Progress p) {
        if (ready()) { if (p != null) post(p, null, false); return; }
        final String version = latestKnown(), url = apkKnown();
        new Thread(() -> {
            File f = file();
            try {
                if (p != null) post(p, "Downloading\u2026", false);
                HttpURLConnection h = open(url);
                try (InputStream in = h.getInputStream(); OutputStream out = new FileOutputStream(f)) {
                    byte[] buf = new byte[16384]; int n; long total = 0;
                    while ((n = in.read(buf)) > 0) { out.write(buf, 0, n); total += n; if (total > 20_000_000) throw new Exception("too large"); }
                } finally { h.disconnect(); }
                String why = verify(f);
                if (why != null) { f.delete(); throw new SecurityException("The download was refused: " + why + "."); }
                sp.edit().putString("ready", version).apply();
                if (p != null) post(p, null, false);
            } catch (SecurityException e) {
                if (p != null) post(p, e.getMessage(), true);
            } catch (Exception e) {
                f.delete();
                if (p != null) post(p, "Download failed. Try again later, or use Download from GitHub.", true);
            }
        }).start();
    }

    /** Opens the download, following GitHub's redirect to its file storage on another host. */
    private static HttpURLConnection open(String url) throws Exception {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setInstanceFollowRedirects(true);
        h.setConnectTimeout(15_000); h.setReadTimeout(60_000);
        h.setRequestProperty("User-Agent", "VNDHome-updater");
        int code = h.getResponseCode();
        for (int hop = 0; code / 100 == 3 && hop < 3; hop++) {
            String loc = h.getHeaderField("Location");
            h.disconnect();
            h = (HttpURLConnection) new URL(loc).openConnection();
            h.setRequestProperty("User-Agent", "VNDHome-updater");
            code = h.getResponseCode();
        }
        if (code != 200) { h.disconnect(); throw new Exception("download failed"); }
        return h;
    }

    /** Reads the latest release on a background thread; the result arrives on the main thread. */
    void check(Result r) {
        new Thread(() -> {
            String latest = null, apk = null, error = null;
            HttpURLConnection h = null;
            try {
                h = (HttpURLConnection) new URL(API).openConnection();
                h.setConnectTimeout(10_000); h.setReadTimeout(15_000);
                h.setRequestProperty("Accept", "application/vnd.github+json");
                h.setRequestProperty("User-Agent", "VNDHome-updater");
                if (h.getResponseCode() != 200) throw new Exception("GitHub answered " + h.getResponseCode());
                JSONObject j = new JSONObject(read(h.getInputStream()));
                latest = j.getString("tag_name").replaceFirst("^v", "");
                JSONArray assets = j.optJSONArray("assets");
                if (assets != null) for (int i = 0; i < assets.length(); i++) {
                    JSONObject a = assets.getJSONObject(i);
                    if (a.getString("name").matches(ASSET)) apk = a.getString("browser_download_url");
                }
                sp.edit().putLong("checked", System.currentTimeMillis()).putString("latest", latest)
                    .putString("apk", apk == null ? "" : apk).apply();
            } catch (Exception e) {
                error = "Could not reach GitHub";
            } finally { if (h != null) h.disconnect(); }
            final String fl = latest, fa = apk, fe = error;
            main.post(() -> r.done(fl, fa, fe));
        }).start();
    }

    /** Hands the downloaded, checked file to Android's installer, which asks the person to confirm. */
    void install(Progress p) {
        prefetch((m, failed) -> {
            if (failed) { p.step(m, true); return; }
            if (m != null) { p.step(m, false); return; }
            new Thread(() -> {
                try {
                    PackageInstaller pi = c.getPackageManager().getPackageInstaller();
                    PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
                    params.setAppPackageName(c.getPackageName());
                    int id = pi.createSession(params);
                    try (PackageInstaller.Session s = pi.openSession(id)) {
                        try (InputStream in = new FileInputStream(file()); OutputStream out = s.openWrite("VNDHome.apk", 0, -1)) {
                            byte[] buf = new byte[16384]; int n;
                            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                            s.fsync(out);
                        }
                        post(p, "Waiting for your confirmation\u2026", false);
                        Intent done = new Intent(c, InstallReceiver.class);
                        PendingIntent pe = PendingIntent.getBroadcast(c, 0, done,
                            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
                        s.commit(pe.getIntentSender());
                    }
                } catch (Exception e) {
                    post(p, "Update failed. Try again later, or update with ./vnd.sh home install.", true);
                }
            }).start();
        });
    }

    private void post(Progress p, String m, boolean failed) { main.post(() -> p.step(m, failed)); }

    private static String read(InputStream in) throws Exception {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        byte[] buf = new byte[8192]; int n;
        while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
        in.close();
        return b.toString("UTF-8");
    }
}
