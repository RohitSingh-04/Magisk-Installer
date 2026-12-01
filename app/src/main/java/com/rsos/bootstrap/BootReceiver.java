package com.rsos.bootstrap;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) return;

        new Thread(() -> {
            try {
                PackageManager pm = context.getPackageManager();
                boolean needInstall = false;
                try {
                    ApplicationInfo info = pm.getApplicationInfo("com.topjohnwu.magisk", 0);
                    File installedApk = new File(info.sourceDir);
                    if (installedApk.length() < 3000000L) {
                        needInstall = true; // Only Magisk stub is present
                    }
                } catch (PackageManager.NameNotFoundException e) {
                    needInstall = true; // Not installed at all
                }

                File sourceApk = new File("/system/etc/magisk_install.apk");
                if (needInstall && sourceApk.exists()) {
                    PackageInstaller installer = pm.getPackageInstaller();
                    PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(
                            PackageInstaller.SessionParams.MODE_FULL_INSTALL);
                    int sessionId = installer.createSession(params);
                    PackageInstaller.Session session = installer.openSession(sessionId);

                    try (InputStream in = new FileInputStream(sourceApk);
                         OutputStream out = session.openWrite("magisk", 0, sourceApk.length())) {
                        byte[] buffer = new byte[65536];
                        int c;
                        while ((c = in.read(buffer)) != -1) {
                            out.write(buffer, 0, c);
                        }
                        session.fsync(out);
                    }

                    Intent callbackIntent = new Intent(context, BootReceiver.class);
                    PendingIntent pendingIntent = PendingIntent.getBroadcast(
                            context, 0, callbackIntent, PendingIntent.FLAG_IMMUTABLE);
                    session.commit(pendingIntent.getIntentSender());
                    session.close();
                }
            } catch (Exception e) {
                android.util.Log.e("RSOSBootstrap", "Magisk install failed", e);
            }
        }).start();
    }
}