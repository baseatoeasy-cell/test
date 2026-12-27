#!/bin/bash
# tour.sh step scale spp shots... : contact sheets of several shots, one after the other
cd "$(dirname "$0")"; a=$1; b=$2; c=$3; shift 3; for i in "$@"; do ./essai.sh $i $a $b $c 2>&1 | grep -E 'beings|foule|Error|line|steps|built' | sed "s/^/$i: /"; done
