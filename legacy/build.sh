#!/bin/bash
# Env: SDK (android sdk dir), KS (keystore path), KSPASS, optional KEYALIAS (default salawat), KEYPASS (default = KSPASS).
# Needs: JDK 17, Android SDK (platform android-37.0, build-tools 37.0.0). No Gradle.
set -e
SDK=${SDK:-$HOME/android-sdk}; BT=$SDK/build-tools/37.0.0; AJ=$SDK/platforms/android-37.0/android.jar
KS=${KS:-salawat.keystore}; : ${KSPASS:?set KSPASS}; KEYALIAS=${KEYALIAS:-salawat}; KEYPASS=${KEYPASS:-$KSPASS}
rm -rf out; mkdir -p out/gen out/cls out/dex
$BT/aapt2 compile --dir res -o out/res.zip
$BT/aapt2 link -o out/base.apk -I $AJ --manifest AndroidManifest.xml --java out/gen --min-sdk-version 26 --target-sdk-version 37 --version-code 27 --version-name 1.17 out/res.zip -A assets
javac -encoding UTF-8 -source 11 -target 11 -classpath $AJ -d out/cls out/gen/com/salawat/reminder/R.java src/com/salawat/reminder/*.java
(cd out/cls && jar cf ../app.jar .)
java -Xmx600m -cp $BT/lib/d8.jar com.android.tools.r8.R8 --release --min-api 26 --lib $AJ --pg-conf proguard.txt --output out/dex out/app.jar
cp out/base.apk out/u.apk; (cd out/dex && zip -q -j ../u.apk classes.dex)
$BT/zipalign -f -p 4 out/u.apk out/a.apk
$BT/apksigner sign --ks $KS --ks-pass pass:$KSPASS --key-pass pass:$KEYPASS --ks-key-alias $KEYALIAS --out out/salawat-futuhat.apk out/a.apk
echo built out/salawat-futuhat.apk
