#!/bin/sh
set -e
cd "$(dirname "$0")"
mkdir -p out/test
javac --release 8 -encoding UTF-8 -Xlint:-options -d out/test src/uz/tv/home/Namoz.java src/uz/tv/home/Uz.java src/uz/tv/home/Fon.java src/uz/tv/home/Vaqt.java src/uz/tv/home/Kasr.java src/uz/tv/home/Toplam.java test/Check.java
java -cp out/test Check test

# APKs
BT=$HOME/Android/Sdk/build-tools/34.0.0
JAR=$HOME/Android/Sdk/platforms/android-34/android.jar
# Keep key.jks: a new key cannot update the installed launcher.
BACKUP=../keys/uz.tv.home-key.jks
if [ ! -f key.jks ] && [ -f "$BACKUP" ]; then
  echo "key.jks missing: restore it from $BACKUP" >&2
  exit 1
fi
[ -f key.jks ] || keytool -genkeypair -keystore key.jks -storepass android -keypass android \
  -alias k -keyalg RSA -keysize 2048 -validity 10000 -dname CN=home

# apk OUT MANIFEST RES SOURCES...
apk() {
  out=$1 man=$2 res=$3; shift 3
  rm -rf out/cls out/gen out/res.zip out/base.apk out/aligned.apk out/classes.dex
  mkdir -p out/cls out/gen
  "$BT/aapt2" compile --dir "$res" -o out/res.zip
  "$BT/aapt2" link --manifest "$man" -I "$JAR" --java out/gen -o out/base.apk out/res.zip
  javac -nowarn -encoding UTF-8 -Xlint:-options -source 8 -target 8 -bootclasspath "$JAR:$BT/core-lambda-stubs.jar" -d out/cls \
    "$@" $(find out/gen -name '*.java')
  # d8 8.2.2 NPEs on javac-21 anonymous/inner classes: use lambdas, static nested or top-level classes only
  "$BT/d8" --release --lib "$JAR" --min-api 26 --output out $(find out/cls -name '*.class')
  (cd out && zip -q base.apk classes.dex)
  "$BT/zipalign" -f 4 out/base.apk out/aligned.apk
  "$BT/apksigner" sign --v4-signing-enabled false --ks key.jks --ks-pass pass:android --out "$out" out/aligned.apk
  ls -l "$out"
}
S=src/uz/tv/home
apk home.apk AndroidManifest.xml res $S/Namoz.java $S/Uz.java $S/Fon.java $S/Home.java $S/AllApps.java $S/Kasr.java $S/Toplam.java $S/Javob.java $S/Shakl.java $S/Masala.java
apk qorovul.apk qorovul/AndroidManifest.xml qorovul/res $S/Vaqt.java $S/Qorovul.java $S/Bonus.java
