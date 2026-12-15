#!/usr/bin/env bash
#
# The PS5 app (com.homestead.ps5): builds ps5.apk beside this script, signed with
# Homestead's key. Same tools and key settings as ../../build.sh.
#
#   tools/ps5-app/build.sh            build + sign
#   tools/ps5-app/build.sh install    also adb install -r to $ADB_TARGET
set -euo pipefail
cd "$(dirname "$0")"
for d in "$HOME/AppData/Local/Android/Sdk" "$HOME/Android/Sdk" "$HOME/Library/Android/sdk"; do
  [ -d "$d" ] && DEFAULT_SDK="$d" && break
done
SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-${DEFAULT_SDK:-$HOME/Android/Sdk}}}"
BT="${ANDROID_BUILD_TOOLS:-$SDK/build-tools/36.1.0}"
ANDROID_JAR="${ANDROID_JAR:-$SDK/platforms/android-34/android.jar}"
KEYDIR="${HOMESTEAD_KEYDIR:-$HOME/.homestead-keys}"
KEYSTORE="${HOMESTEAD_KEYSTORE:-$KEYDIR/homestead-release.keystore}"
KEYALIAS="${HOMESTEAD_KEYALIAS:-homestead}"
ADB="${ADB:-$SDK/platform-tools/adb}"
if [ -z "${HOMESTEAD_KEYPASS:-}" ]; then
  HOMESTEAD_KEYPASS=$(grep -m1 '^Password:' "$KEYDIR/KEY-INFO.txt" | sed 's/^Password: *//' | awk '{print $1}')
fi

B=build
rm -rf "$B" ps5.apk && mkdir -p "$B/res/drawable-nodpi" "$B/classes" "$B/dex"
java ../MakeArt.java "$B/res/drawable-nodpi" ps5 >/dev/null
"$BT/aapt2" compile --dir "$B/res" -o "$B/res.zip"
"$BT/aapt2" link -I "$ANDROID_JAR" --manifest AndroidManifest.xml --min-sdk-version 22 \
  --target-sdk-version 30 -o "$B/unsigned.apk" "$B/res.zip"
javac -source 8 -target 8 -nowarn -bootclasspath "$ANDROID_JAR" -d "$B/classes" \
  $(find src -name '*.java') 2>&1 | grep -v "bootstrap classpath\|^warning\|^1 warning" || true
"$BT/d8" --min-api 22 --lib "$ANDROID_JAR" --output "$B/dex" $(find "$B/classes" -name '*.class')
cp "$B/unsigned.apk" "$B/with-dex.apk" && (cd "$B/dex" && zip -q ../with-dex.apk classes.dex)
"$BT/zipalign" -f 4 "$B/with-dex.apk" "$B/aligned.apk"
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-key-alias "$KEYALIAS" --ks-pass "pass:$HOMESTEAD_KEYPASS" \
  --out ps5.apk "$B/aligned.apk"
rm -rf "$B"
echo "==> ps5.apk $(stat -c %s ps5.apk 2>/dev/null || stat -f %z ps5.apk) bytes"
if [ "${1:-}" = "install" ]; then "$ADB" -s "$ADB_TARGET" install -r ps5.apk; fi
