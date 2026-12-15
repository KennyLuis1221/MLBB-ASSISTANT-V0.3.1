#!/bin/bash
set -euo pipefail
lib="${GRADLE_HOME:?Informe o diretório do Gradle 8.9}/lib"
assets="$1/android-app/app/src/main/assets"
src="$1/android-app/app/src/main/java/com/mlbb/assistant"
base="$(dirname "$0")"
jar="$(mktemp -d)/checks.jar"
java -cp "$lib/*" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-reflect -no-stdlib -classpath "$lib/kotlin-stdlib-1.9.23.jar" -d "$jar" "$src"/{GameData13,Patch15,Strategy13,StrategicEngine,Recipe131,Combat132,Effects16,Tactics132,Team15,Loadout14,Draft14,HeroCatalog,ItemReference,DraftRules,BuildCompare14}.kt "$base"/{RegressaoBase,VerificarCatalogo}.kt
for test in VerificarCatalogoKt RegressaoBaseKt; do
  java -Xmx1g -cp "$jar:$lib/*" "$test" "$assets/strategy13.tsv" "$base/estatisticas-2026-12-14.tsv"
done
