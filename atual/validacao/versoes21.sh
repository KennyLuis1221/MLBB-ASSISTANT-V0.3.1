#!/bin/bash
# Usar na raiz de um clone Git com o histórico das três revisões.
set -euo pipefail
lib="${GRADLE_HOME:?Informe o diretório do Gradle 8.9}/lib"
tmp=$(mktemp -d)
src=android-app/app/src/main/java/com/mlbb/assistant
for pair in 19:02fa4b3 20:8fbe8f7 21:e3a53f1; do
  v=${pair%:*}
  ref=${pair#*:}
  mkdir "$tmp/$v"
  git archive "$ref" "$src" | tar x -C "$tmp/$v"
  files=("$tmp/$v/$src"/{GameData13,Patch15,Strategy13,StrategicEngine,Recipe131,Combat132,Effects16,Tactics132,Team15,Loadout14,Draft14,HeroCatalog,ItemReference,DraftRules,BuildCompare14,StrategicMemory,SituationCache}.kt)
  if [ "$v" -ge 20 ]; then files+=("$tmp/$v/$src/Collective20.kt"); fi
  if [ "$v" -ge 21 ]; then files+=("$tmp/$v/$src/Knowledge21.kt" validacao/Load21.kt); fi
  java -cp "$lib/*" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-reflect -no-stdlib -classpath "$lib/kotlin-stdlib-1.9.23.jar" -d "$tmp/$v.jar" "${files[@]}"
done
bash validacao/comparar21.sh "$tmp"/{19,20,21}.jar
