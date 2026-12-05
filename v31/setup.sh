#!/bin/bash
# Prepares the workspace for Twitch 31.8.0 (run inside the builder container, once per Twitch bundle).
# Expects the repo at /repo with the bundle of split apks as /repo/twitch.zip.
set -e
cd /usr/build

[ -f /repo/twitch.zip ] || (echo "/repo/twitch.zip not found" && exit 1)

# the splits stay untouched, only the code of the base apk is changed
rm -rf split work
mkdir split
unzip -q -o /repo/twitch.zip "*.apk" -d split

# These smali and Hermes hooks are tied to this exact Twitch release. Check the
# base APK itself rather than trusting the bundle filename or metadata.
SOURCE_BADGING=$("$ANDROID_SDK_ROOT/build-tools/30.0.3/aapt2" dump badging split/base.apk)
SOURCE_PACKAGE=${SOURCE_BADGING%%$'\n'*}
if [[ "$SOURCE_PACKAGE" != *"name='tv.twitch.android.app'"* ||
      "$SOURCE_PACKAGE" != *"versionCode='3108006'"* ||
      "$SOURCE_PACKAGE" != *"versionName='31.8.0'"* ]]; then
    echo "ERROR: v31 hooks require Twitch 31.8.0 (versionCode 3108006)." >&2
    echo "Found: $SOURCE_PACKAGE" >&2
    exit 1
fi

# compare with https://twitch.tv/.well-known/assetlinks.json
TWITCH_SHA="1338F9B049893CC70B78432A177582F90BD4BC6296EA4ED35BCC7DF59687AC53"
java -jar $UBER_APK_SIGNER_PATH -y --verifySha256 $TWITCH_SHA -a split > verify.log || (cat verify.log && echo "ERROR: not signed by Twitch" && exit 1)

# -r: do not decode the resources, apktool can not rebuild them for this version
java -jar $APKTOOL_PATH d -r -f split/base.apk -o work

# reference for apply_hooks.sh
cd work
printf "build\ndist\n.bttv-generated-dex-dir\n" > .gitignore
git init -q
git add -A
git commit -q -m "base"
git tag base
cd ..

# The mod Gradle project is copied separately by build_mod.sh, so changing
# mod sources does not invalidate Docker's decoded Twitch APK cache.

echo "done, next: apply_hooks.sh and build_mod.sh"
