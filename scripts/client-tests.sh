#!/usr/bin/env bash
# Runs the client tests: a real Minecraft client in a virtual screen (Xvfb), driven by
# real mouse and key events. Screenshots go to fabric/build/run/clientGameTest/screenshots.
#
# Usage: scripts/client-tests.sh
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."

if ! command -v xvfb-run >/dev/null 2>&1; then
	echo "xvfb-run not found. Install it first (Debian/Ubuntu: sudo apt install xvfb)." >&2
	exit 1
fi

rm -rf fabric/build/run/clientGameTest/screenshots
# -a picks a free display number; 854x480 is the size the tests expect (GUI scale 2).
xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew :fabric:runClientGameTest --console=plain "$@"
echo "Screenshots: fabric/build/run/clientGameTest/screenshots"
