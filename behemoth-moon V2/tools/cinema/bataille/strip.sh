#!/bin/bash
# strip.sh frames scale spp cols shots... : the shots, big pictures, in /tmp/bat/vv.jpg
cd "$(dirname "$0")"; F=$1; SC=$2; SP=$3; C=$4; shift 4; bash vue.sh $F $SC $SP "$@" 2>&1 | grep -vE "CUEW|^$"; L=""; for n in "$@"; do L="$L $(ls /tmp/bat/v${n}o/*.png)"; done; montage $L -tile ${C}x -geometry 560x+2+2 /tmp/bat/vv.jpg; identify /tmp/bat/vv.jpg | cut -d' ' -f3
