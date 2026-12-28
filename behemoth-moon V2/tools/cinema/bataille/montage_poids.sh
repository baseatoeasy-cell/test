cd /tmp/film; D=$(python3 -c "print(10746/60)"); L=/tmp/hq_passe
V="[0:v]fade=t=in:st=0:d=0.9,fade=t=out:st=$(echo "$D-1.5"|bc):d=1.4,tpad=stop_mode=add:stop_duration=1.6:color=black,pad=1920:1080:0:92:black,format=yuv420p[v]"
X="-r 60 -c:v libx264 -preset slow -profile:v high -b:v 17700k -maxrate 34M -bufsize 60M"
ffmpeg -v error -y -f concat -safe 0 -i l.txt -filter_complex "$V" -map "[v]" $X -pass 1 -passlogfile $L -an -f null /dev/null
ffmpeg -v error -y -f concat -safe 0 -i l.txt -i /tmp/bat/son5.wav -filter_complex "$V" -map "[v]" -map 1:a $X -pass 2 -passlogfile $L -c:a aac -b:a 320k -shortest -movflags +faststart /tmp/bat/hq2.mp4; echo fini
