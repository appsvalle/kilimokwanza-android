#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
export JAVA_HOME="${JAVA_HOME:-/Applications/Android Studio.app/Contents/jbr/Contents/Home}"
SDK="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
TOOLS="$SDK/build-tools/${ANDROID_BUILD_TOOLS:-37.0.0}"
JAR="$SDK/platforms/${ANDROID_PLATFORM:-android-37.0}/android.jar"
VARIANT="${APP_VARIANT:-ci}"
case "$VARIANT" in
  ci) PACKAGE=org.kilimokwanza.ci; LABEL='Kilimo Kwanza CI';;
  release) PACKAGE=org.kilimokwanza.news; LABEL='Kilimo Kwanza';;
  *) echo 'APP_VARIANT must be ci or release'; exit 1;;
esac
mkdir -p build/classes build/dex build/generated dist
python3 - "$PACKAGE" "$LABEL" <<'PY'
from pathlib import Path
import sys
package,label=sys.argv[1:]
s=Path('AndroidManifest.xml').read_text().replace('package="org.kilimokwanza.news"','package="'+package+'"').replace('android:label="Kilimo Kwanza"','android:label="'+label+'"').replace('android:name=".MainActivity"','android:name="org.kilimokwanza.news.MainActivity"')
Path('build/AndroidManifest.xml').write_text(s)
PY
"$TOOLS/aapt2" compile --dir res -o build/resources.zip
"$TOOLS/aapt2" link -I "$JAR" --manifest build/AndroidManifest.xml --custom-package org.kilimokwanza.news --java build/generated -o build/resources.apk build/resources.zip
sources=(); while IFS= read -r -d '' f; do sources+=("$f"); done < <(find src build/generated -name '*.java' -print0)
"$JAVA_HOME/bin/javac" --release 8 -encoding UTF-8 -classpath "$JAR" -d build/classes "${sources[@]}"
"$JAVA_HOME/bin/jar" cf build/app.jar -C build/classes .
"$TOOLS/d8" --min-api 26 --lib "$JAR" --output build/dex build/app.jar
cp build/resources.apk build/unsigned.apk
(cd build/dex && zip -q ../unsigned.apk classes.dex)
"$TOOLS/zipalign" -f 4 build/unsigned.apk "dist/Kilimo-Kwanza-1.0.0-$VARIANT-unsigned.apk"
echo "Built unsigned $VARIANT variant. No signing key was read."
