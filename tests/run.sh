#!/bin/bash
set -euo pipefail
d=$(mktemp -d)
trap 'rm -rf "$d"' EXIT
for name in sky jpeg framing; do
    g++ -std=c++17 -O2 tests/$name.cpp -I/usr/include/opencv4 -lopencv_calib3d -lopencv_imgproc -lopencv_core -o "$d/$name"
done
"$d/sky"
"$d/framing"
python3 tests/sequence.py "$d/images"
python3 -c 'import cv2,sys,glob
for f in sorted(glob.glob(sys.argv[1]+"/*")):sys.stdout.buffer.write(cv2.imread(f,0).tobytes())' "$d/images" | "$d/jpeg"
