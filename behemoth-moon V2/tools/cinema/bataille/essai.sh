#!/bin/bash
# essai.sh shot step scale spp : quick look at a shot
cd /tmp/bat/w; D=/tmp/bat/e$1; rm -rf $D ${D}o; /tmp/bv/bin/python film.py $1 0 200 $2 $3 $4 $D 2>&1 | grep -vE "INFO|^$|Saved|CUEW"; /tmp/bv/bin/python pose.py $D ${D}o 2>&1 | grep -v "^[0-9]"; montage ${D}o/*.png -tile 3x -geometry 640x+2+2 /tmp/bat/e$1.jpg
