#!/usr/bin/env bash
# Compile locally with a JDK (17+) and installed Android SDK package platforms;android-37.0.
set -euo pipefail
cd "$(dirname "$0")/.."
: "${ANDROID_HOME:=${ANDROID_SDK_ROOT:-}}"
if [ -z "$ANDROID_HOME" ] || [ ! -f "$ANDROID_HOME/platforms/android-37.0/android.jar" ]; then
  echo 'Install Android SDK platforms;android-37.0, build-tools and platform-tools first.' >&2
  exit 2
fi
export ANDROID_HOME
mkdir -p app/src/main/res/font
[ -s app/src/main/res/font/fredoka.ttf ] || curl --fail --location --retry 2 'https://raw.githubusercontent.com/google/fonts/main/ofl/fredoka/Fredoka%5Bwdth%2Cwght%5D.ttf' -o app/src/main/res/font/fredoka.ttf
[ -s app/src/main/res/font/huninn.ttf ] || curl --fail --location --retry 2 'https://raw.githubusercontent.com/justfont/open-huninn-font/f240f9071a78298f379bc087cae2010df11cf477/font/jf-openhuninn-2.1.ttf' -o app/src/main/res/font/huninn.ttf
# profile.json, if present, is private. Do not publish the resulting APK.
./gradlew :app:assembleRelease --no-daemon --console=plain "$@"
