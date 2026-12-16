#!/bin/bash
set -eu
status=0
gradle --no-daemon -PmlbbCommit="$GITHUB_SHA" :app:connectedDebugAndroidTest || status=$?
out="$GITHUB_WORKSPACE/screens-$1"
adb pull /sdcard/bm-shots "$out"
adb pull /sdcard/Pictures/bm-panel/. "$out/"
for name in inicio modulo-{0..6} build avancado privacidade relatorio minimo compacto expandido detalhes; do
    test -s "$out/$name.png"
done
exit "$status"
