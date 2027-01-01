#!/bin/bash
# Runs the game for the sky captures (CI only): run_game.sh <tag> <resolution> <minutes>
# Stops early if the mods fail to load or the game crashes; prints the capture tool's progress.
G="$HOME/game"
TAG="$1"
RES="$2"
MAX="$3"
mkdir -p "$G/logs"
rm -f "$G/logs/latest.log"
xvfb-run -a -s "-screen 0 1280x720x24" env LIBGL_ALWAYS_SOFTWARE=1 \
  portablemc --main-dir "$HOME/mc" start forge::1.20.1-${FORGE:-47.4.0} --mc-dir "$G" -u SkyTester --resolution "$RES" \
  --jvm-arg=-Xmx${XMX:-3G} --jvm-arg=-Dbehemothmoon.skyshots=true --jvm-arg="-Dbehemothmoon.skyshots.tag=$TAG" $(for a in $EXTRA_JVM; do printf -- "--jvm-arg=%s " "$a"; done) > "$TAG.log" 2>&1 &
PID=$!
END=$((SECONDS + MAX * 60))
SEEN=0
while kill -0 "$PID" 2>/dev/null; do
  sleep 15
  L="$G/logs/latest.log"
  if [ -f "$L" ]; then
    N=$(grep -c "\[SkyShots\]" "$L")
    if [ "$N" -gt "$SEEN" ]; then
      grep "\[SkyShots\]" "$L" | tail -n +$((SEEN + 1)) | cut -c1-220
      SEEN=$N
    fi
    if grep -qE "Encountered an unexpected exception|This crash report has been saved" "$L" "$TAG.log"; then
      echo "!!! crash in the game"
      grep -hE -A45 "Encountered an unexpected exception|Reported exception|This crash report has been saved" "$L" | head -90
      pkill -f "portablemc" ; pkill -f "java.*-Dbehemothmoon.skyshots" ; break
    fi
    if [ $((SECONDS - ${LAST:=$SECONDS})) -gt "${SILENCE:-150}" ] && [ "$N" -gt 0 ] && [ "$N" -eq "${LASTN:-0}" ]; then
      echo "!!! nothing new for ${SILENCE:-150} s: the threads"
      P=$(pgrep -f "java.*-Dbehemothmoon.skyshots" | tail -1); jstack "$P" 2>/dev/null | grep -A28 "Render thread\|Server thread" | head -80; tail -25 "$L"
      pkill -f "portablemc" ; pkill -f "java.*-Dbehemothmoon.skyshots" ; break
    fi
    if [ "$N" -ne "${LASTN:-0}" ]; then LAST=$SECONDS; LASTN=$N; fi
    if grep -qE "Cowardly refusing|ModLoadingException|Mod loading has failed|---- Minecraft Crash Report" "$L" "$TAG.log"; then
      echo "!!! the game failed to load or crashed"
      grep -E "ModLoadingException|requires|Crash|Exception" "$L" | head -20
      sleep 5
      pkill -f "portablemc" ; pkill -f "java.*-Dbehemothmoon.skyshots" ; break
    fi
  fi
  if [ "$SECONDS" -gt "$END" ]; then
    echo "!!! time limit"
    pkill -f "portablemc" ; pkill -f "java.*-Dbehemothmoon.skyshots" ; break
  fi
done
wait "$PID" 2>/dev/null
cp "$G/logs/latest.log" "$TAG-latest.log" 2>/dev/null || true
ls "$G/screenshots" 2>/dev/null | grep -c "^$TAG" || true
