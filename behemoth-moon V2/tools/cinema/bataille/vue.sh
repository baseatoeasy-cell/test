#!/bin/bash
# vue.sh frames scale spp shots... : a strip of a few frames of each shot, two at a time -> /tmp/bat/v<shot>.jpg
cd "$(dirname "$0")"; F=$1; SC=$2; SP=$3; shift 3
one(){ n=$1; D=/tmp/bat/v$n; rm -rf $D ${D}o; L=$(python3 - <<P
import re
s=open('plans.py').read(); m=dict((int(a),float(b)) for a,b in re.findall(r'(\d+):\(([\d.]+),',s)); print(max(1,int(m[$n]*60/$F)))
P
); /tmp/bv/bin/python plateau.py $n $((L/3)) 3000 $L $SC $SP $D > /tmp/bat/v$n.log 2>&1; grep -E "Error|Traceback" /tmp/bat/v$n.log | head -3; /tmp/bv/bin/python pose.py $D ${D}o >/dev/null 2>&1; montage ${D}o/*.png -tile ${F}x -geometry 640x+2+2 /tmp/bat/v$n.jpg; echo fini $n $(grep built /tmp/bat/v$n.log) $(grep soldats /tmp/bat/v$n.log); }
export -f one; export F SC SP
printf "%s\n" "$@" | xargs -P 2 -I{} bash -c 'one {}'
