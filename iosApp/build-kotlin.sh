#!/bin/sh
# Builds the Kotlin code as the Rates framework, with its texts and icons. Xcode runs this on every build.
set -e

# Xcode doesn't have the terminal's variables when it is opened from the Dock.
if [ -z "$JAVA_HOME" ]; then
    JAVA_HOME=$(/usr/libexec/java_home -v 21)
    export JAVA_HOME
fi
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Library/Android/sdk}"

cd "$SRCROOT/.."
./gradlew :ui:embedAndSignAppleFrameworkForXcode
