#!/usr/bin/env bash
# Builds MonthCalendar.apk without Gradle.
# Needs: JDK 17+, and the Debian/Ubuntu packages
#   android-sdk-platform-23 aapt zipalign apksigner dalvik-exchange
set -euo pipefail
cd "$(dirname "$0")"

SDK_JAR=/usr/lib/android-sdk/platforms/android-23/android.jar
OUT=build
KS=release.keystore
KS_PASS=monthcal

python3 tools/gen_layout.py
rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/apk"

echo "== aapt"
aapt package -f -m \
  -J "$OUT/gen" -M AndroidManifest.xml -S res -I "$SDK_JAR" \
  --min-sdk-version 23 --target-sdk-version 34 \
  -F "$OUT/apk/unsigned.apk"

echo "== javac"
javac -nowarn -Xlint:-options -source 8 -target 8 -encoding UTF-8 \
  -bootclasspath "$SDK_JAR" -d "$OUT/classes" \
  $(find src "$OUT/gen" -name '*.java')

echo "== dex"
dalvik-exchange --dex --min-sdk-version=23 --output="$OUT/apk/classes.dex" "$OUT/classes"

echo "== package"
( cd "$OUT/apk" && aapt add -f unsigned.apk classes.dex >/dev/null )
zipalign -f -p 4 "$OUT/apk/unsigned.apk" "$OUT/apk/aligned.apk"

if [ ! -f "$KS" ]; then
  keytool -genkeypair -keystore "$KS" -storepass "$KS_PASS" -keypass "$KS_PASS" \
    -alias monthcal -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Month Calendar Widget"
fi
apksigner sign --ks "$KS" --ks-pass "pass:$KS_PASS" --ks-key-alias monthcal \
  --out "$OUT/MonthCalendar.apk" "$OUT/apk/aligned.apk"
apksigner verify --print-certs "$OUT/MonthCalendar.apk" | head -3
echo "Built $OUT/MonthCalendar.apk"
