#!/bin/bash
set -euo pipefail
lib="${GRADLE_HOME:?Informe o diretório do Gradle 8.9}/lib"
assets="$1/android-app/app/src/main/assets"
src="$1/android-app/app/src/main/java/com/mlbb/assistant"
base="$(dirname "$0")"
jar="$(mktemp -d)/checks.jar"
java -cp "$lib/*" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-reflect -no-stdlib -classpath "$lib/kotlin-stdlib-1.9.23.jar" -d "$jar" "$src"/{GameData13,Patch15,Strategy13,StrategicEngine,Recipe131,Combat132,Effects16,Tactics132,Team15,Loadout14,Draft14,HeroCatalog,ItemReference,DraftRules,BuildCompare14,StrategicMemory,Collective20,Knowledge21,SituationCache}.kt "$base"/{Load21,RegressaoBase,Perfis,Cenarios,Sequencia,Progressao,Auditoria20,Independente,Cobertura20,Busca20}.kt
java -Xmx1g -cp "$jar:$lib/*" RegressaoBaseKt "$assets/strategy13.tsv"
java -Xmx1g -cp "$jar:$lib/*" PerfisKt "$assets/strategy13.tsv" "$base/../evidencias/v21"
java -Xmx1g -cp "$jar:$lib/*" CenariosKt "$assets/strategy13.tsv" > "$base/../evidencias/v21/cenarios_A_J.tsv"
java -Xmx1g -cp "$jar:$lib/*" SequenciaKt "$assets/strategy13.tsv" > "$base/../evidencias/v21/sequencia.txt"
java -Xmx1g -cp "$jar:$lib/*" ProgressaoKt "$assets/strategy13.tsv" > "$base/../evidencias/v21/progressao.tsv" 2> "$base/../evidencias/v21/progressao.txt"
out="$base/../evidencias/v21"
mkdir -p "$out"
java -Xmx1g -cp "$jar:$lib/*" Auditoria20Kt "$assets/strategy13.tsv" > "$out/atual.tsv"
java -Xmx1g -cp "$jar:$lib/*" Cobertura20Kt "$assets/strategy13.tsv" > "$out/cobertura.txt"
java -Xmx1g -cp "$jar:$lib/*" IndependenteKt "$assets/strategy13.tsv" final > "$out/final-core.tsv"
java -Xmx1g -cp "$jar:$lib/*" Busca20Kt "$assets/strategy13.tsv" > "$out/busca.tsv"
