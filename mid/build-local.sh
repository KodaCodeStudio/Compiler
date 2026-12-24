#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
source "$ROOT/mid/upstream.lock"
WORK="$ROOT/.mid-upstream"
if [[ ! -d "$WORK/.git" ]]; then
  mkdir -p "$WORK"
  git -C "$WORK" init
  git -C "$WORK" remote add origin "$MID_UPSTREAM_REPOSITORY"
fi
git -C "$WORK" fetch --depth=1 origin "$MID_UPSTREAM_COMMIT"
git -C "$WORK" checkout --detach FETCH_HEAD
python3 -m pip install --user pillow
cp "$ROOT/mid/branding/patch_mid.py" "$WORK/.mid-patch.py"
(
  cd "$WORK"
  python3 -m py_compile .mid-patch.py
  python3 .mid-patch.py
  python3 packaging/android/build_apk.py --profile release --abi arm64-v8a
)
APK="$WORK/target/android/mid-${MID_APP_VERSION}-arm64-v8a.apk"
test -s "$APK"
printf 'Verified APK file exists: %s\n' "$APK"
sha256sum "$APK"
