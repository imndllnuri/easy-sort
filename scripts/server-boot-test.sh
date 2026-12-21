#!/usr/bin/env bash
# Starts a dedicated (headless) server of one loader with Easy Sort (and the test add-ons it loads), waits until it says "Done",
# then stops it. This catches client-only code that leaks into the server (a crash at start-up).
#
#   scripts/server-boot-test.sh fabric|neoforge
set -uo pipefail
cd "$(dirname "$0")/.."
LOADER="${1:?fabric or neoforge}"

DIR="$LOADER/run"
[ "$LOADER" = neoforge ] && DIR="$LOADER/runs/server"
mkdir -p "$DIR"
echo "eula=true" > "$DIR/eula.txt"
LOG="${SERVER_LOG:-$(mktemp)}"
FIFO="$(mktemp -u)"
mkfifo "$FIFO"
TASK=":$LOADER:runServer"
./gradlew "$TASK" --console=plain < "$FIFO" > "$LOG" 2>&1 &
PID=$!
exec 3> "$FIFO"
for i in $(seq 1 240); do
	if grep -q 'Done (' "$LOG"; then
		echo "stop" >&3
		sleep 8
		break
	fi
	if ! kill -0 "$PID" 2>/dev/null; then break; fi
	sleep 2
done
exec 3>&-
kill "$PID" 2>/dev/null
wait "$PID" 2>/dev/null
rm -f "$FIFO"
if grep -q 'Done (' "$LOG" && ! grep -q -E 'NoClassDefFoundError|Crash report|has failed to load|ModLoadingException' "$LOG"; then
	grep -E 'Easy Sort add-ons|Done \(' "$LOG"
	echo "SERVER BOOT PASSED ($LOADER)"
else
	tail -40 "$LOG"
	echo "SERVER BOOT FAILED ($LOADER)"
	exit 1
fi
