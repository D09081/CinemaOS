# CinemaOS

A lightweight Android TV home-screen prototype for the onn. Google TV Streaming Stick.

## First build
Push to `main` or run **Actions → Build CinemaOS APK → Run workflow**.
The debug APK is published as the `CinemaOS-debug` workflow artifact.

## Install
Download `app-debug.apk` on the TV and open it with a file manager. Android will ask to allow installation from that source. After installation, press Home and choose CinemaOS as the home app if Android offers the choice.

## Notes
- This is a launcher app, not a firmware replacement.
- It does not root the device, disable Google TV components, or change system partitions.
- The app list is populated from launchable apps already installed on the device.
- The first build is an unsigned debug APK for personal testing.
