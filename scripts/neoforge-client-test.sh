#!/usr/bin/env bash
# Plays the real NeoForge game in a virtual screen (Xvfb): makes a world, presses an add-on key and
# clicks an add-on button, in the inventory and in a chest. Exits non-zero if something fails.
set -euo pipefail
cd "$(dirname "$0")/.."
rm -f neoforge/runs/clienttest/clienttest-result.txt
mkdir -p neoforge/runs/clienttest
timeout 900 xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew :neoforge:runClientTest --console=plain "$@"
cat neoforge/runs/clienttest/clienttest-result.txt
grep -q PASSED neoforge/runs/clienttest/clienttest-result.txt
