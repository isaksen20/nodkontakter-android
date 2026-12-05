#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
python3 scripts/localization/check.py
./gradlew :app:verifyStableCore :app:testDebugUnitTest :app:assembleDebug :app:lintDebug --console=plain
