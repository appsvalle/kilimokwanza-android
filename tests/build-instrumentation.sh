#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
export JAVA_HOME="${JAVA_HOME:-/Applications/Android Studio.app/Contents/jbr/Contents/Home}"
SDK="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
TOOLS="$SDK/build-tools/${ANDROID_BUILD_TOOLS:-37.0.0}"
JAR="$SDK/platforms/${ANDROID_PLATFORM:-android-37.0}/android.jar"
APP_VARIANT=ci bash build.sh
mkdir -p build/instrumentation/classes build/instrumentation/dex
"$TOOLS/aapt2" link -I "$JAR" --manifest tests/AndroidManifest.xml -o build/instrumentation/resources.apk
"$JAVA_HOME/bin/javac" --release 8 -encoding UTF-8 -classpath "$JAR:build/app.jar" -d build/instrumentation/classes tests/ReaderInstrumentation.java
"$JAVA_HOME/bin/jar" cf build/instrumentation/tests.jar -C build/instrumentation/classes .
"$TOOLS/d8" --min-api 26 --lib "$JAR" --output build/instrumentation/dex build/instrumentation/tests.jar
cp build/instrumentation/resources.apk build/instrumentation/unsigned.apk
(cd build/instrumentation/dex && zip -q ../unsigned.apk classes.dex)
"$TOOLS/zipalign" -f 4 build/instrumentation/unsigned.apk dist/Kilimo-Kwanza-tests-unsigned.apk
echo 'Unsigned isolated Android reader tests built.'
