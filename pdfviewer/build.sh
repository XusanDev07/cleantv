#!/bin/sh
# Builds pdf.apk without gradle. Keep key.jks: updates must be signed with the same key.
set -e
cd "$(dirname "$0")"
BT=$HOME/Android/Sdk/build-tools/34.0.0
JAR=$HOME/Android/Sdk/platforms/android-34/android.jar
rm -rf out && mkdir -p out/cls
"$BT/aapt2" link --manifest AndroidManifest.xml -I "$JAR" -o out/base.apk
javac -nowarn -Xlint:-options -source 8 -target 8 -bootclasspath "$JAR:$BT/core-lambda-stubs.jar" -d out/cls src/uz/tv/pdf/Main.java
"$BT/d8" --release --lib "$JAR" --min-api 21 --output out out/cls/uz/tv/pdf/*.class
(cd out && zip -q base.apk classes.dex)
"$BT/zipalign" -f 4 out/base.apk out/aligned.apk
[ -f key.jks ] || keytool -genkeypair -keystore key.jks -storepass android -keypass android \
  -alias k -keyalg RSA -keysize 2048 -validity 10000 -dname CN=pdf
"$BT/apksigner" sign --ks key.jks --ks-pass pass:android --out pdf.apk out/aligned.apk
ls -l pdf.apk
