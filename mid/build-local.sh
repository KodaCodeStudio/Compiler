#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
source "$ROOT/mid/upstream.lock"
WORK="$ROOT/.mid-upstream"
if [[ ! -d "$WORK/.git" ]]; then
  mkdir -p "$WORK"
  git -C "$WORK" init
  git -C "$WORK" remote add origin https://github.com/starling-client/starling.git
fi
git -C "$WORK" fetch --depth=1 origin "$MID_UPSTREAM_COMMIT"
git -C "$WORK" checkout --detach FETCH_HEAD
python3 -m pip install --user pillow
cp "$ROOT/mid/branding/patch_mid.py" "$WORK/.mid-patch.py"
(
  cd "$WORK"
  python3 .mid-patch.py
  python3 packaging/android/build_apk.py --profile release --abi arm64-v8a
)
