#!/bin/bash
# leger.sh <rushs dir> <son.wav> <out.mp4> [video kb/s] : the light film for the mod (1280x720, 60 images a second, two passes)
cd "$1"; rm -f l2.txt; for f in p??-*.mp4; do echo "file '$PWD/$f'" >> l2.txt; done; R=${4:-3850}; L=/tmp/leger_passe
D=$(for f in p??-*.mp4; do ffprobe -v error -count_packets -select_streams v -show_entries stream=nb_read_packets -of csv=p=0 $f; done | awk '{s+=$1} END {print s/60}')
V="[0:v]hqdn3d=1.2:1.2:3:3,scale=1280:598:flags=lanczos,fade=t=in:st=0:d=0.9,fade=t=out:st=$(echo "$D-1.5"|bc):d=1.4,tpad=stop_mode=add:stop_duration=1.6:color=black,pad=1280:720:0:61:black,format=yuv420p[v]"
X="-r 60 -c:v libx264 -preset slow -tune film -profile:v high -level 4.0 -g 120 -b:v ${R}k -maxrate 9000k -bufsize 14000k"
ffmpeg -v error -y -f concat -safe 0 -i l2.txt -filter_complex "$V" -map "[v]" $X -pass 1 -passlogfile $L -an -f null /dev/null
ffmpeg -v error -y -f concat -safe 0 -i l2.txt -i "$2" -filter_complex "$V" -map "[v]" -map 1:a $X -pass 2 -passlogfile $L -c:a aac -b:a 160k -ar 48000 -shortest -movflags +faststart "$3"
echo fini
