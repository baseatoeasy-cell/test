#!/bin/bash
# lot.sh shot first last scale spp out.mp4 : renders a piece of a shot, paints it and encodes it
set -e; cd "$(dirname "$0")"; D=$(mktemp -d); PY=${PY:-python}; export FPS=${FPS:-60}
$PY plateau.py $1 $2 $3 1 $4 $5 $D 2>&1 | grep -vE "INFO|^$|Saved|CUEW|^image|Deprec|use_nodes"; $PY pose.py $D $D/o | tail -1
if [ "$4" -ge 75 ]; then CRF=${CRF:-17}; PF=yuv420p; fi
ffmpeg -v error -y -framerate $FPS -start_number $2 -i $D/o/s$(printf %02d $1)_%04d.png -c:v libx264 -preset slow -crf ${CRF:-9} -pix_fmt ${PF:-yuv444p} "$6"
