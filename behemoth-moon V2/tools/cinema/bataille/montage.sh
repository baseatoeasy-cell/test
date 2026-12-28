#!/bin/bash
# montage.sh <rushs dir> <son.wav> <out.mp4> [crf] : joins the pieces, adds the bars, the fades and the sound
cd "$1"; rm -f l.txt; for f in p??-*.mp4; do echo "file '$PWD/$f'" >> l.txt; done
D=$(for f in p??-*.mp4; do ffprobe -v error -count_packets -select_streams v -show_entries stream=nb_read_packets -of csv=p=0 $f; done | awk '{s+=$1} END {print s/60}'); echo "film $D s"
ffmpeg -v error -y -f concat -safe 0 -i l.txt -i "$2" -filter_complex "[0:v]scale=1920:896:flags=lanczos,fade=t=in:st=0:d=0.9,fade=t=out:st=$(echo "$D-1.5"|bc):d=1.4,tpad=stop_mode=add:stop_duration=1.6:color=black,pad=1920:1080:0:92:black,format=yuv420p[v]" -map "[v]" -map 1:a -r 60 -c:v libx264 -preset ${PRE:-slow} -crf ${4:-18} -maxrate ${MR:-22M} -bufsize 48M -profile:v high -c:a aac -b:a 320k -shortest -movflags +faststart "$3"
