#!/usr/bin/env bash
# Build VNDHome.apk from source. Needs: JDK 11+, Android build-tools (aapt2, d8, zipalign, apksigner) and an android.jar (API 33).
# Usage: BUILD_TOOLS=/path/to/build-tools/34.0.0 ANDROID_JAR=/path/to/platforms/android-33/android.jar ./build.sh
set -e; cd "$(dirname "$0")"
: "${BUILD_TOOLS:?set BUILD_TOOLS to an Android build-tools folder}"; : "${ANDROID_JAR:?set ANDROID_JAR to platforms/android-33/android.jar}"
KS="${KEYSTORE:-vndhome.keystore}"; KP="${KEYPASS:-vndhome}"
rm -rf build && mkdir -p build/obj
"$BUILD_TOOLS/aapt2" compile --dir res -o build/res.zip
"$BUILD_TOOLS/aapt2" link -o build/base.apk --manifest AndroidManifest.xml -I "$ANDROID_JAR" build/res.zip
javac -nowarn -g:none -source 8 -target 8 -bootclasspath "$ANDROID_JAR" -classpath "$ANDROID_JAR:$BUILD_TOOLS/core-lambda-stubs.jar" -d build/obj src/com/hoanghuynh/vndhome/*.java
(cd build/obj && jar cf ../classes.jar .)
"$BUILD_TOOLS/d8" --release --lib "$ANDROID_JAR" --min-api 28 --output build build/classes.jar
cp build/base.apk build/unsigned.apk && (cd build && zip -qj unsigned.apk classes.dex)
"$BUILD_TOOLS/zipalign" -f 4 build/unsigned.apk build/aligned.apk
[ -f "$KS" ] || keytool -genkeypair -keystore "$KS" -storepass "$KP" -keypass "$KP" -alias vndhome -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=VND Home"
ALIAS="${KEYALIAS:-$(keytool -list -keystore "$KS" -storepass "$KP" 2>/dev/null | awk -F, '/PrivateKeyEntry/{print $1; exit}')}"
"$BUILD_TOOLS/apksigner" sign --ks "$KS" --ks-pass "pass:$KP" --ks-key-alias "$ALIAS" --out VNDHome.apk build/aligned.apk
rm -f VNDHome.apk.idsig; "$BUILD_TOOLS/apksigner" verify VNDHome.apk && echo "built $(pwd)/VNDHome.apk"
# Note: an APK signed with a different key cannot update an installed copy; vnd.sh home install reinstalls in that case.
