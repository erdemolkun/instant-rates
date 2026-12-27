#!/bin/sh
# Gives the app the version in gradle.properties, counted as in app/build.gradle.kts. Xcode runs this on every build.
set -e

part() {
    sed -n "s/^version$1 *= *\([0-9][0-9]*\).*/\1/p" "$SRCROOT/../gradle.properties"
}
major=$(part Major) minor=$(part Minor) patch=$(part Patch) build=$(part Build)

# Apple allows three numbers at most, so the build is only in the version code.
name="$major.$minor"
if [ "$patch" != 0 ]; then name="$name.$patch"; fi
code=$((major * 1000000 + minor * 10000 + patch * 100 + build))

plist="$TARGET_BUILD_DIR/$INFOPLIST_PATH"
/usr/libexec/PlistBuddy -c "Set :CFBundleShortVersionString $name" -c "Set :CFBundleVersion $code" "$plist"
echo "Version $name ($code)"
