#!/usr/bin/env bash
#
# The shortcut apps, each a launcher entry of its own for a Homestead action (for Couch TV,
# which lists one app per package), signed with Homestead's key:
#   ps5.apk       com.homestead.ps5        PS5: switch the LG TV to the PS5 (ConsoleActivity)
#   amazon.apk    com.homestead.amazonhome Amazon Home, with Couch TV's watcher paused (AmazonActivity)
#   appstore.apk  com.homestead.appstore   Appstore, the same way
# Same tools and key settings as ../../build.sh.
#
#   tools/shortcut-apps/build.sh            build + sign
#   tools/shortcut-apps/build.sh install    also adb install -r to $ADB_TARGET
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

one() {   # one <apk name> <package> <label> <Homestead activity> <target> <art>
  local B="build-$1"
  rm -rf "$B" "$1.apk" "$1.apk.idsig" && mkdir -p "$B/res/drawable-nodpi" "$B/classes" "$B/dex"
  java ../MakeArt.java "$B/res/drawable-nodpi" "$6" >/dev/null
  sed -e "s|@PKG@|$2|" -e "s|@LABEL@|$3|" -e "s|@ACTIVITY@|$4|" -e "s|@TARGET@|$5|" AndroidManifest.xml > "$B/AndroidManifest.xml"
  "$BT/aapt2" compile --dir "$B/res" -o "$B/res.zip"
  "$BT/aapt2" link -I "$ANDROID_JAR" --manifest "$B/AndroidManifest.xml" --min-sdk-version 22 \
    --target-sdk-version 30 -o "$B/unsigned.apk" "$B/res.zip"
  javac -source 8 -target 8 -nowarn -bootclasspath "$ANDROID_JAR" -d "$B/classes" \
    $(find src -name '*.java') 2>&1 | grep -v "bootstrap classpath\|^warning\|^1 warning" || true
  "$BT/d8" --min-api 22 --lib "$ANDROID_JAR" --output "$B/dex" $(find "$B/classes" -name '*.class')
  cp "$B/unsigned.apk" "$B/with-dex.apk" && (cd "$B/dex" && zip -q ../with-dex.apk classes.dex)
  "$BT/zipalign" -f 4 "$B/with-dex.apk" "$B/aligned.apk"
  "$BT/apksigner" sign --ks "$KEYSTORE" --ks-key-alias "$KEYALIAS" --ks-pass "pass:$HOMESTEAD_KEYPASS" \
    --out "$1.apk" "$B/aligned.apk"
  rm -rf "$B"
  echo "==> $1.apk $(stat -c %s "$1.apk" 2>/dev/null || stat -f %z "$1.apk") bytes"
  if [ "$INSTALL" = 1 ]; then "$ADB" -s "$ADB_TARGET" install -r "$1.apk"; fi
}
INSTALL=0; [ "${1:-}" = "install" ] && INSTALL=1
one ps5      com.homestead.ps5        "PS5"         ConsoleActivity ""       ps5
one amazon   com.homestead.amazonhome "Amazon Home" AmazonActivity  home     amazon
one appstore com.homestead.appstore   "Appstore"    AmazonActivity  appstore appstore
