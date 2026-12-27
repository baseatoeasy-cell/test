#!/bin/bash
# essai.sh shot step scale spp [first] [last]: quick look at a shot (contact sheet)
cd "$(dirname "$0")"; D=/tmp/bat/e$1; rm -rf $D ${D}o; /tmp/bv/bin/python plateau.py $1 ${5:-0} ${6:-2000} $2 $3 $4 $D 2>&1 | grep -vE "INFO|^$|Saved|CUEW"; /tmp/bv/bin/python pose.py $D ${D}o 2>&1 | grep -v "^[0-9]"; montage ${D}o/*.png -tile 4x -geometry 640x+2+2 /tmp/bat/e$1.jpg
