#!/usr/bin/env bash
set -e
BASE="$(cd "$(dirname "$0")" && pwd)"
BT="$HOME/android-sdk/build-tools/35.0.0"
AJ="$HOME/android-sdk/platforms/android-35/android.jar"
AAPT2="$(command -v aapt2)"
D8="java -cp $BT/lib/d8.jar com.android.tools.r8.D8"
ZIPALIGN="$(command -v zipalign)"
APKSIGNER="$(command -v apksigner)"
cd "$BASE"

rm -rf build/compiled.zip build/gen build/classes build/dex build/*.apk build/assets
mkdir -p build/gen build/classes build/dex build/assets signed

echo "[1/6] compiling resources"
"$AAPT2" compile --dir res -o build/compiled.zip

echo "[2/6] linking resources + manifest"
"$AAPT2" link -o build/linked.apk -I "$AJ" --manifest AndroidManifest.xml \
    -R build/compiled.zip --java build/gen \
    --min-sdk-version 31 --target-sdk-version 33 \
    --version-code 2 --version-name 1.1.0 --auto-add-overlay

echo "[3/6] compiling java"
find src build/gen -name '*.java' > build/sources.txt
javac -encoding UTF-8 -source 17 -target 17 -Xlint:-options -cp "$AJ" -d build/classes @build/sources.txt

echo "[4/6] dexing"
find build/classes -name '*.class' > build/classlist.txt
$D8 --lib "$AJ" --output build/dex @build/classlist.txt

echo "[5/6] packing + aligning"
cp -r assets/* build/assets/ 2>/dev/null || true
python3 pack.py build/linked.apk build/dex/classes.dex build/packed.apk build/assets
"$ZIPALIGN" -f 4 build/packed.apk build/aligned.apk

echo "[6/6] signing"
if [ ! -f rayos.jks ]; then
  keytool -genkeypair -alias rayos -keyalg RSA -keysize 2048 -validity 10000 \
    -keystore rayos.jks -storepass rayosdesktop -keypass rayosdesktop \
    -dname "CN=RAY OS Desktop, OU=RAY OS, O=Sneezer Ray, L=NA, ST=NA, C=KE" >/dev/null 2>&1
fi
"$APKSIGNER" sign --ks rayos.jks --ks-pass pass:rayosdesktop --key-pass pass:rayosdesktop \
    --out signed/RayOSDesktop.apk build/aligned.apk
"$APKSIGNER" verify --verbose signed/RayOSDesktop.apk | head -20
ls -lh signed/RayOSDesktop.apk
