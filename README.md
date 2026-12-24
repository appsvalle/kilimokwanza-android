# Kilimo Kwanza Android

[![Android CI](https://github.com/appsvalle/kilimokwanza-android/actions/workflows/android.yml/badge.svg)](https://github.com/appsvalle/kilimokwanza-android/actions/workflows/android.yml)

A native Java news reader for [Kilimokwanza.org](https://kilimokwanza.org/), covering African agriculture and food systems. Source-only edition of the existing Android 1.0.0 app.

## What it does

- Reads public articles from the WordPress REST API using Android Views.
- Offers keyword search, sections, pagination and sharing.
- Preserves original article dates.
- Opens the original page in the system browser for photos, video and downloads.
- Uses no WordPress account or embedded staff credentials.

The original 1.0 reader does not implement offline saved articles or dark mode. This repository does not contain the website, its database, editorial media or production signing keys.

## Build

Requires Python 3, zip, JDK 17+ and an Android SDK. Set `JAVA_HOME` and `ANDROID_HOME`. CI uses compile API 36, Build Tools 36.0.0 and JDK 17. The local defaults match the original Mac toolchain (android-37.0 / 37.0.0); override them as below.

```sh
export ANDROID_PLATFORM=android-36
export ANDROID_BUILD_TOOLS=36.0.0
APP_VARIANT=ci bash build.sh
APP_VARIANT=release bash build.sh
```

Outputs are **unsigned** and ignored by Git. `ci` uses the separate `org.kilimokwanza.ci` package. `release` uses `org.kilimokwanza.news`; publishing an update still needs the owner's private production certificate and a release review. Neither command locates, generates or reads a signing key.

## Automatic checks

Pushes to `main`, pull requests and manual Actions runs build both unsigned variants and the test package. A disposable API 35 Android emulator runs 12 checks against the existing reader's actual parsing, original-date formatting, HTML/Unicode handling, missing-field handling and bounded error-response helpers. The tests use invented input and never launch the reader activity or request the live website.

The workflow has read-only repository permissions. Its test-only certificate is generated temporarily on the hosted runner, masked from logs and deleted after use. No repository secret, preview key or production key is used. Only short test reports are uploaded, for five days. No APK, keystore, release or website deployment is published by CI.

These are build and reader-helper checks, not full phone or live-site integration coverage. See [tests/README.md](tests/README.md).

## Licence

Android code: [Apache-2.0](LICENSE). Kilimo Kwanza's name, logo, photographs and article content remain outside the software licence. No private records, site backups or published APK files are included.
