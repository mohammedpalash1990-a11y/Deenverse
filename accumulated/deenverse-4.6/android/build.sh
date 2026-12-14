#!/bin/bash
# Manual Android build (no Gradle): aapt2 + javac + d8 + zipalign + apksigner
set -e
ROOT="$(cd "$(dirname "$0")" && pwd)"
export JAVA_HOME="$ROOT/tools/jdk"
export PATH="$JAVA_HOME/bin:$PATH"
BT="$ROOT/tools/sdk/build-tools/34.0.0"
ANDROID_JAR="$ROOT/tools/sdk/platforms/android-34/android.jar"
APP="$ROOT/app/src/main"
OUT="$ROOT/build"
mkdir -p "$OUT/classes" "$OUT/dex" "$OUT/res-compiled"

# 1. Compile resources
"$BT/aapt2" compile --dir "$APP/res" -o "$OUT/res-compiled/res.zip"

# 2. Link resources + manifest + assets -> unsigned APK (proto format copy for AAB)
"$BT/aapt2" link -o "$OUT/deenverse-unsigned.apk" \
  -I "$ANDROID_JAR" \
  --manifest "$APP/AndroidManifest.xml" \
  -A "$APP/assets" \
  "$OUT/res-compiled/res.zip" \
  --auto-add-overlay
"$BT/aapt2" link --proto-format -o "$OUT/deenverse-proto.apk" \
  -I "$ANDROID_JAR" \
  --manifest "$APP/AndroidManifest.xml" \
  -A "$APP/assets" \
  "$OUT/res-compiled/res.zip" \
  --auto-add-overlay

# 3. Compile Java
"$JAVA_HOME/bin/javac" -encoding UTF-8 -source 8 -target 8 -bootclasspath "$ANDROID_JAR" \
  -d "$OUT/classes" \
  "$APP/java/com/mohammedpalash/deenverse/MainActivity.java" \
  "$APP/java/com/mohammedpalash/deenverse/DailyHadithReceiver.java" \
  "$APP/java/com/mohammedpalash/deenverse/PrayerReceiver.java" \
  "$APP/java/com/mohammedpalash/deenverse/AudioService.java"

# 4. Dex
"$BT/d8" --lib "$ANDROID_JAR" --min-api 24 --output "$OUT/dex" \
  $(find "$OUT/classes" -name '*.class')

# 5. Add classes.dex to APK, align, sign
cd "$OUT"
cp deenverse-unsigned.apk deenverse-with-dex.apk
python3 -c "
import zipfile
z=zipfile.ZipFile('deenverse-with-dex.apk','a',zipfile.ZIP_DEFLATED)
z.write('dex/classes.dex','classes.dex')
z.close()
"
"$BT/zipalign" -f 4 deenverse-with-dex.apk deenverse-aligned.apk
"$BT/apksigner" sign \
  --ks "$ROOT/deenverse-release.keystore" \
  --ks-pass pass:$KEYSTORE_PASS \
  --key-pass pass:$KEYSTORE_PASS \
  --ks-key-alias deenverse \
  --out "$ROOT/Deenverse-4.6.apk" \
  deenverse-aligned.apk
echo "APK done: $ROOT/Deenverse-4.6.apk"
