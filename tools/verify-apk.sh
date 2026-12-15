#!/usr/bin/env bash
set -euo pipefail
tools="${ANDROID_HOME:?}/build-tools/35.0.0"
"$tools/zipalign" -c -P 16 4 "$1"
"$tools/apksigner" verify --verbose "$1"
"$tools/aapt" dump badging "$1" | grep -E '^package:|targetSdkVersion|native-code'
dir=$(mktemp -d)
trap 'rm -rf "$dir"' EXIT
unzip -q "$1" 'lib/*/*.so' -d "$dir"
for library in "$dir"/lib/*/*.so; do
  echo "$library"
  alignments=$(readelf -Wl "$library" | awk '/ LOAD / {print $NF}')
  test -n "$alignments"
  for alignment in $alignments; do (( alignment >= 16384 )); done
done
