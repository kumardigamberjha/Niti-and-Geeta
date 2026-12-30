# Niti & Geeta — Offline Android App Project

This Android project wraps your 100% offline **Niti & Geeta** app (502 quotes + 100 backdrops + Wallpaper Studio) with zero internet permissions (`blockNetworkLoads = true`), native Gallery wallpaper saving, and local photo/quote file picking.

Requires Android 12 or newer.

## Option 1: Build APK with Android Studio (Local)
1. Unzip this folder and open it in **Android Studio**.
2. Wait for Gradle Sync to finish.
3. Click **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. Transfer `app/build/outputs/apk/debug/app-debug.apk` to your Android phone and install it.

## Option 2: Build APK Free in the Cloud (No Android Studio Needed)
1. Create a new GitHub repository and upload all files from this unzipped folder.
2. Open the **Actions** tab on GitHub — the included workflow (`Build Niti & Geeta APK`) will automatically compile the APK in ~2 minutes.
3. Download the **NitiAndGeeta-APK** artifact, unzip it, and install `app-debug.apk` on your phone.
