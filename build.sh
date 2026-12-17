#!/usr/bin/env bash
# Builds build/wrist-guard.apk inside a throwaway JDK container.
# The Android SDK is cached in the "android-sdk" Docker volume.
#
# Release signing: set SIGNING_KEYSTORE (path inside this repo, gitignored),
# SIGNING_KEY_ALIAS and the password: either SIGNING_STORE_PASSWORD or
# SIGNING_STORE_PASSWORD_FILE (path inside this repo, gitignored).
# Without them a local debug key (debug.keystore) is generated and used.
set -euo pipefail
cd "$(dirname "$0")"

docker run --rm \
    -v "$PWD":/src:z -w /src \
    -v android-sdk:/sdk \
    -e HOST_UID="$(id -u)" -e HOST_GID="$(id -g)" \
    -e DEBIAN_FRONTEND=noninteractive \
    -e SIGNING_KEYSTORE -e SIGNING_STORE_PASSWORD -e SIGNING_STORE_PASSWORD_FILE -e SIGNING_KEY_ALIAS -e SIGNING_KEY_PASSWORD \
    eclipse-temurin:17-jdk bash -euo pipefail -c '
SDK=/sdk
API=36
MIN_API=30
BT_VERSION=36.0.0
CMDLINE_ZIP=commandlinetools-linux-13114758_latest.zip

command -v zip >/dev/null || { apt-get update -qq && apt-get install -y -qq unzip zip >/dev/null 2>&1; }

if [ ! -x "$SDK/cmdline-tools/latest/bin/sdkmanager" ]; then
    curl -fsSL -o /tmp/cmdline.zip "https://dl.google.com/android/repository/$CMDLINE_ZIP"
    unzip -q /tmp/cmdline.zip -d /tmp/cmdline
    mkdir -p "$SDK/cmdline-tools"
    mv /tmp/cmdline/cmdline-tools "$SDK/cmdline-tools/latest"
fi
SDKMANAGER="$SDK/cmdline-tools/latest/bin/sdkmanager"
yes | "$SDKMANAGER" --sdk_root="$SDK" --licenses >/dev/null || true
"$SDKMANAGER" --sdk_root="$SDK" "platforms;android-$API" "build-tools;$BT_VERSION" >/dev/null

BT="$SDK/build-tools/$BT_VERSION"
JAR="$SDK/platforms/android-$API/android.jar"

rm -rf build && mkdir -p build/classes
"$BT/aapt2" link -o build/unsigned.apk -I "$JAR" --manifest AndroidManifest.xml \
    --min-sdk-version "$MIN_API" --target-sdk-version "$API"
javac --release 17 -classpath "$JAR" -d build/classes $(find src -name "*.java")
"$BT/d8" --min-api "$MIN_API" --lib "$JAR" --output build $(find build/classes -name "*.class")
(cd build && zip -q unsigned.apk classes.dex)
"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk

if [ -n "${SIGNING_KEYSTORE:-}" ]; then
    echo "Signing with release key from $SIGNING_KEYSTORE"
    KS="$SIGNING_KEYSTORE"
    ALIAS="$SIGNING_KEY_ALIAS"
    if [ -n "${SIGNING_STORE_PASSWORD_FILE:-}" ]; then
        STORE_PASS_ARG="file:$SIGNING_STORE_PASSWORD_FILE"
    else
        STORE_PASS_ARG="pass:$SIGNING_STORE_PASSWORD"
    fi
    KEY_PASS_ARGS=()
    [ -n "${SIGNING_KEY_PASSWORD:-}" ] && KEY_PASS_ARGS=(--key-pass "pass:$SIGNING_KEY_PASSWORD")
else
    echo "SIGNING_KEYSTORE not set: signing with local debug key"
    KS=debug.keystore ALIAS=debug STORE_PASS_ARG=pass:android KEY_PASS_ARGS=()
    [ -f "$KS" ] || keytool -genkeypair -keystore "$KS" -storepass android -keypass android \
        -alias "$ALIAS" -keyalg RSA -keysize 2048 -validity 36500 -dname "CN=Wrist Guard Debug" >/dev/null 2>&1
fi
"$BT/apksigner" sign --ks "$KS" --ks-key-alias "$ALIAS" \
    --ks-pass "$STORE_PASS_ARG" "${KEY_PASS_ARGS[@]}" \
    --v4-signing-enabled false --out build/wrist-guard.apk build/aligned.apk

chown -R "$HOST_UID:$HOST_GID" build
[ -f debug.keystore ] && chown "$HOST_UID:$HOST_GID" debug.keystore || true
'
echo "Built: $PWD/build/wrist-guard.apk"
