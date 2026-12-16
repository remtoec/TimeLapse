#!/bin/bash
set -euo pipefail
d=$(mktemp -d)
trap 'rm -rf "$d"' EXIT
for name in sky jpeg framing tripod tilt trail_mask; do
    g++ -std=c++17 -O2 tests/$name.cpp -I/usr/include/opencv4 -lopencv_calib3d -lopencv_imgproc -lopencv_core -o "$d/$name"
done
"$d/sky"
"$d/tilt"
"$d/trail_mask"
"$d/tripod"
"$d/tripod" --generate | python3 tests/tripod_jpeg.py | "$d/tripod" --verify-jpegs
"$d/framing"
python3 tests/sequence.py "$d/images"
python3 -c 'import cv2,sys,glob
for f in sorted(glob.glob(sys.argv[1]+"/*")):sys.stdout.buffer.write(cv2.imread(f,0).tobytes())' "$d/images" | "$d/jpeg"
if [[ ${FULL_FRAMING:-0} == 1 ]]; then
    python3 tests/sequence.py "$d/full" --full
    python3 -c 'import cv2,sys,glob
for path in sorted(glob.glob(sys.argv[1]+"/*.jpg")):
    image=cv2.imread(path,cv2.IMREAD_REDUCED_GRAYSCALE_8)
    sys.stdout.buffer.write(cv2.resize(image,(324,243),interpolation=cv2.INTER_AREA).tobytes())' "$d/full" | "$d/framing" --jpeg-previews
fi
if [[ ${FULL_ASTRO:-0} == 1 ]]; then
    for name in stack registration_full; do
        g++ -std=c++17 -O3 tests/$name.cpp -I/usr/include/opencv4 -lopencv_calib3d -lopencv_imgproc -lopencv_core -o "$d/$name"
    done
    "$d/stack"
    python3 tests/registration_full.py | "$d/registration_full"
fi
