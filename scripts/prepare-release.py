#!/usr/bin/env python3
"""Prepare GitHub assets only after validating APK identity and its existing certificate."""
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess

ROOT = Path(__file__).resolve().parent.parent
config = (ROOT / 'app/build.gradle.kts').read_text()
version = re.search(r'versionName = "([0-9.]+)"', config).group(1)
code = int(re.search(r'versionCode = ([0-9]+)', config).group(1))
min_sdk = int(re.search(r'minSdk = ([0-9]+)', config).group(1))
sdk_path = os.environ.get('ANDROID_HOME') or os.environ.get('ANDROID_SDK_ROOT')
if not sdk_path:
    local = ROOT / 'local.properties'
    if local.exists():
        sdk_path = next((line.partition('=')[2] for line in local.read_text().splitlines() if line.startswith('sdk.dir=')), None)
if not sdk_path:
    raise SystemExit('Set ANDROID_HOME to your Android SDK.')
tools = Path(sdk_path) / 'build-tools/35.0.0'
java_home = os.environ.get('JAVA_HOME')
java = str(Path(java_home) / 'bin/java') if java_home else shutil.which('java')
if not java:
    raise SystemExit('Set JAVA_HOME to JDK 17.')
apk = ROOT / 'app/build/outputs/apk/debug/app-debug.apk'
if not apk.exists():
    raise SystemExit('Build the APK with scripts/verify.sh first.')
verified = subprocess.run([java, '-jar', str(tools / 'lib/apksigner.jar'), 'verify', '--print-certs', str(apk)],
                          check=True, capture_output=True, text=True).stdout
expected = (ROOT / 'release/signing-certificate.sha256').read_text().strip()
if f'certificate SHA-256 digest: {expected}' not in verified:
    raise SystemExit('Wrong signing certificate. Refusing an APK that cannot update existing installations. Set NODKONTAKTER_KEYSTORE to the original private keystore.')
badging = subprocess.run([str(tools / 'aapt'), 'dump', 'badging', str(apk)], check=True, capture_output=True, text=True).stdout
if f"package: name='no.nodkontakter' versionCode='{code}' versionName='{version}'" not in badging:
    raise SystemExit('APK version does not match the build configuration.')
out = ROOT / f'dist/releases/v{version}'
out.mkdir(parents=True, exist_ok=True)
filename = f'nodkontakter-{version}.apk'
destination = out / filename
shutil.copyfile(apk, destination)
manifest = {
    'schemaVersion': 1, 'versionCode': code, 'versionName': version, 'minSdk': min_sdk,
    'apk': {'name': filename, 'size': destination.stat().st_size,
            'sha256': hashlib.sha256(destination.read_bytes()).hexdigest()}
}
(out / 'update.json').write_text(json.dumps(manifest, indent=2) + '\n')
(out / 'SHA256SUMS').write_text(''.join(
    f'{hashlib.sha256((out / name).read_bytes()).hexdigest()}  {name}\n' for name in [filename, 'update.json']))
print(f'Prepared {out.relative_to(ROOT)} with the original signing certificate.')
