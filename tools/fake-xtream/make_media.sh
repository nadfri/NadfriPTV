#!/bin/sh
# Test videos for the fake Xtream server (needs ffmpeg). Invented pictures and tones only.
# movie.mp4: 3 min, 720p, two audio tracks (fre, eng) and English subtitles, for movies and episodes.
# live.ts: 3 min of MPEG-TS, as live channels send it.
set -e
cd "$(dirname "$0")"
mkdir -p media
cat > media/subs.srt <<'SRT'
1
00:00:01,000 --> 00:00:05,000
Test subtitle line one.

2
00:00:06,000 --> 00:00:10,000
Test subtitle line two.
SRT
ffmpeg -y -loglevel error \
  -f lavfi -i testsrc2=size=1280x720:rate=25 -f lavfi -i sine=frequency=440 -f lavfi -i sine=frequency=660 \
  -i media/subs.srt -t 180 \
  -map 0:v -map 1:a -map 2:a -map 3:s -c:v libx264 -preset veryfast -b:v 1500k -g 25 -c:a aac -b:a 96k \
  -c:s mov_text -metadata:s:a:0 language=fre -metadata:s:a:1 language=eng -metadata:s:s:0 language=eng \
  -movflags +faststart media/movie.mp4
ffmpeg -y -loglevel error \
  -f lavfi -i testsrc=size=1280x720:rate=25 -f lavfi -i sine=frequency=550 -t 180 \
  -c:v libx264 -preset veryfast -b:v 1200k -g 25 -c:a aac -b:a 96k -f mpegts media/live.ts
ls -lh media
