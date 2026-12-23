#!/usr/bin/env bash
# Build the Caciocavallo jar used by the Android client.
#
# Input:  the patched Caciocavallo17 jars from runelite-mobile (patched CTCScreen,
#         CTCAndroidInput, CTCDesktopPeer, CTCGraphicsEnvironment without its own
#         SurfaceManagerFactory setup) and the stock cacio-tta-1.18.jar (stock
#         CTCSurfaceManagerFactory / CTCVolatileSurfaceManager, which our premain agent
#         installs).
# Output: android/cacio/cacio-tta-9lite.jar and cacio-shared-SNAPSHOT.jar.
#
# Usage: ./build-cacio-jar.sh [reference-assets-dir]
set -euo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REF="${1:-/tmp/9lite-ref/runelite-mobile/runelite/src/main/assets/components/caciocavallo17}"
STOCK="$HERE/../dev/cacio/cacio-tta-1.18.jar"
OUT_TTA="$HERE/cacio-tta-9lite.jar"
OUT_SHARED="$HERE/cacio-shared-SNAPSHOT.jar"

[ -f "$REF/cacio-tta-1.18-SNAPSHOT.jar" ] || { echo "missing $REF/cacio-tta-1.18-SNAPSHOT.jar" >&2; exit 1; }
[ -f "$REF/cacio-shared-1.18-SNAPSHOT.jar" ] || { echo "missing $REF/cacio-shared-1.18-SNAPSHOT.jar" >&2; exit 1; }
[ -f "$STOCK" ] || { echo "missing $STOCK" >&2; exit 1; }

cp "$REF/cacio-tta-1.18-SNAPSHOT.jar" "$OUT_TTA"
cp "$REF/cacio-shared-1.18-SNAPSHOT.jar" "$OUT_SHARED"

TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
unzip -o -q "$STOCK" \
  'com/github/caciocavallosilano/cacio/ctc/CTCSurfaceManagerFactory.class' \
  'com/github/caciocavallosilano/cacio/ctc/CTCVolatileSurfaceManager.class' \
  -d "$TMP"
(cd "$TMP" && jar uf "$OUT_TTA" \
  com/github/caciocavallosilano/cacio/ctc/CTCSurfaceManagerFactory.class \
  com/github/caciocavallosilano/cacio/ctc/CTCVolatileSurfaceManager.class)

echo "built $OUT_TTA and $OUT_SHARED"
unzip -l "$OUT_TTA" | grep -E "CTCScreen|CTCAndroidInput|CTCSurfaceManagerFactory|CTCGraphicsEnvironment|FontManagerUtil"
