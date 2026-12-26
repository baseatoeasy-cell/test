#!/bin/bash
# lot.sh shot first last scale spp out.mp4 : renders a piece of a shot, paints it and encodes it
set -e; cd "$(dirname "$0")"; D=$(mktemp -d); PY=${PY:-python}
$PY film.py $1 $2 $3 1 $4 $5 $D 2>&1 | grep -vE "INFO|^$|Saved|CUEW"; $PY pose.py $D $D/o | tail -1
ffmpeg -v error -y -framerate 30 -start_number $2 -i $D/o/s$1_%04d.png -c:v libx264 -preset slow -crf ${CRF:-9} -pix_fmt yuv444p "$6"
