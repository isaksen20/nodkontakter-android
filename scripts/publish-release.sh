#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
repository=isaksen20/nodkontakter-android
if test -n "$(git status --porcelain)"; then
    echo 'Commit all source changes before publishing.' >&2
    exit 1
fi
scripts/verify.sh
python3 scripts/prepare-release.py
version=$(python3 -c 'import re; from pathlib import Path; print(re.search(r"versionName = \"([0-9.]+)\"", Path("app/build.gradle.kts").read_text()).group(1))')
tag="v$version"
assets="dist/releases/$tag"
if gh release view "$tag" --repo "$repository" >/dev/null 2>&1; then
    echo 'This release already exists; increase versionName and versionCode first.' >&2
    exit 1
fi
git push origin HEAD:main
git tag "$tag"
git push origin "$tag"
gh release create "$tag" --repo "$repository" --verify-tag --draft --title "Emergency contacts $version" \
    --notes-file RELEASE_NOTES.md "$assets/nodkontakter-$version.apk" "$assets/update.json" "$assets/SHA256SUMS"
# Readers see the new release only after every required asset has been uploaded.
gh release edit "$tag" --repo "$repository" --draft=false --latest
