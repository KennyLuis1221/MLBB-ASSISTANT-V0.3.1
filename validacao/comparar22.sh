#!/bin/bash
set -euo pipefail
lib="$GRADLE_HOME/lib"
tmp=$(mktemp -d)
out=evidencias/v22
mkdir -p "$out"
for pair in 19:02fa4b3 20:8fbe8f7 21:493717d 22:139c413; do
  v=${pair%:*}
  ref=${pair#*:}
  jar=$1
  shift
  cp="$jar:$lib/kotlin-stdlib-1.9.23.jar"
  git show "$ref:android-app/app/src/main/assets/strategy13.tsv" > "$tmp/strategy13.tsv"
  if [ "$v" -ge 21 ]; then
    git show "$ref:android-app/app/src/main/assets/knowledge21.tsv" > "$tmp/knowledge21.tsv"
    cp validacao/Independente.kt "$tmp"
  else
    sed 's/load21(args\[0\])/File(args[0]).inputStream().use(GameData13::install)/' validacao/Independente.kt > "$tmp/Independente.kt"
  fi
  java -cp "$lib/*" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-reflect -no-stdlib -classpath "$cp" -d "$tmp/$v.jar" "$tmp/Independente.kt"
  for series in inicial final v21 campo;do
    java -Xmx1g -cp "$tmp/$v.jar:$cp" IndependenteKt "$tmp/strategy13.tsv" "$series" > "$out/$series-$v.tsv"
  done
done
