# Magisk-Installer (`com.rsos.bootstrap`)

A lightweight Android privileged system app (`Bootstrap.apk`) built for custom ROMs and wiped/cloned environments (such as LineageOS 19.1 / RSOS on Android 12) to automatically restore the full Magisk APK after a factory reset (`Format Data`) without SELinux `init` domain denials.

## Overview

When wiping `/data` or cloning a custom Android build, Magisk's root daemon (`magiskd`) can persist via `boot.img`, while the Magisk manager app either disappears or is replaced by a lightweight stub. Running `pm install` directly from `/system` or `/system_ext` `init` `.rc` scripts on Android 12 often fails due to SELinux `u:r:init:s0` execution/transition restrictions.

**Magisk-Installer** solves this by running as a privileged app (`com.rsos.bootstrap`) with `BootReceiver` listening for `android.intent.action.BOOT_COMPLETED`. Once booted, it checks `com.topjohnwu.magisk`—if missing or smaller than 3 MB (stub), it installs the full APK stored at `/system/etc/magisk_install.apk` via Android's `PackageInstaller` session API.

## Project Structure

* `app/src/main/java/com/rsos/bootstrap/BootReceiver.java` — `BroadcastReceiver` that listens for `BOOT_COMPLETED`, checks `com.topjohnwu.magisk` size/presence, and streams `/system/etc/magisk_install.apk` into a `PackageInstaller` session.
* `app/src/main/AndroidManifest.xml` — Declares `com.rsos.bootstrap`, `RECEIVE_BOOT_COMPLETED`, `INSTALL_PACKAGES`, `REQUEST_INSTALL_PACKAGES`, and `BootReceiver`.
* `app/build.gradle.kts` — Configures `compileSdk = 35`, `minSdk = 29`, `targetSdk = 34`, and `androidResources { noCompress += "arsc" }` so `resources.arsc` stays uncompressed (`Stored`) for system partition deployment.

## Building in Android Studio

1. Open the project in **Android Studio** and sync Gradle (`app/build.gradle.kts` uses `androidResources { noCompress += "arsc" }`).
2. Select **Build > Generate Signed App Bundle or APK > APK**.
3. Choose or create a signing keystore, select the **release** variant, and generate the APK.
4. Rename the output APK to `Bootstrap.apk` and copy it to your device storage (e.g., `/sdcard/Bootstrap.apk` or `/sdcard1/Bootstrap.apk`).

## Deploying to `/system/priv-app/` (Custom Recovery)

On Android 12 with privileged permission enforcement (`ro.control_privapp_permissions=enforce`), any `/system/priv-app/` app requesting `INSTALL_PACKAGES` must have a matching `<privapp-permissions>` whitelist XML in `/system/etc/permissions/`.

1. Boot into custom recovery (such as OrangeFox Recovery), mount **System**, and open the recovery terminal.
2. Place `Bootstrap.apk` and create the permission whitelist XML:

```bash
mkdir -p /system/priv-app/Bootstrap
cp /sdcard1/Bootstrap.apk /system/priv-app/Bootstrap/Bootstrap.apk

cat << 'EOF' > /system/etc/permissions/privapp-permissions-bootstrap.xml
<?xml version="1.0" encoding="utf-8"?>
<permissions>
    <privapp-permissions package="com.rsos.bootstrap">
        <permission name="android.permission.INSTALL_PACKAGES" />
    </privapp-permissions>
</permissions>
EOF

chown -R 0:0 /system/priv-app/Bootstrap /system/etc/permissions/privapp-permissions-bootstrap.xml
chmod 0755 /system/priv-app/Bootstrap
chmod 0644 /system/priv-app/Bootstrap/Bootstrap.apk /system/etc/permissions/privapp-permissions-bootstrap.xml
```

1. Ensure `/system/etc/magisk_install.apk` is present on `/system/etc/` with `0:0` ownership and `0644` permissions.

2. ``Reboot`` to System.

## Verification

After booting into Android, verify that `INSTALL_PACKAGES` is granted to `com.rsos.bootstrap`:

```bash
dumpsys package com.rsos.bootstrap | grep INSTALL_PACKAGES
```

Expected output includes android.permission.`INSTALL_PACKAGES: granted=true.`

## Disclaimer
- Modifying system partitions, SELinux permissions, and root/boot components can cause bootloops or data loss if mismatched with your ROM or device. Always keep backups and test carefully.
- only suitable for `onclite` device
  
Repository: https://github.com/RohitSingh-04/Magisk-Installer
