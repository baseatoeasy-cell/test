#!/bin/bash
# montage.sh <rushs dir> <son.wav> <out.mp4> : joins the pieces, adds the bars, the last fade and the sound
cd "$1"; rm -f l.txt; for f in p?-*.mp4; do echo "file '$PWD/$f'" >> l.txt; done
ffmpeg -v error -y -f concat -safe 0 -i l.txt -i "$2" -filter_complex "[0:v]scale=1920:896:flags=lanczos,fade=t=in:st=0:d=0.25,fade=t=out:st=18.62:d=0.18,tpad=stop_mode=add:stop_duration=1.6:color=black,pad=1920:1080:0:92:black,format=yuv420p[v]" -map "[v]" -map 1:a -r 30 -c:v libx264 -preset slow -crf 17 -maxrate 30M -bufsize 60M -c:a aac -b:a 256k -shortest -movflags +faststart "$3"
