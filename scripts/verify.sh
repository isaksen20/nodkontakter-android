#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
./gradlew :app:verifyStableCore :app:testDebugUnitTest :app:assembleDebug :app:lintDebug --console=plain
