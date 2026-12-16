#!/bin/bash
# Passar os jars de 19, 20 e 21 compilados separadamente e o caminho do TSV comum.
set -eu
lib="$GRADLE_HOME/lib"
tmp=$(mktemp -d)
for v in 19 20 21; do
  jar=$1
  shift
  cp="$jar:$lib/kotlin-stdlib-1.9.23.jar"
  sed 's/load21(args\[0\])/File(args[0]).inputStream().use(GameData13::install)/' validacao/Independente.kt > "$tmp/Independente.kt"
  if [ "$v" = 21 ]; then cp validacao/Independente.kt "$tmp"; fi
  java -cp "$lib/*" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-reflect -no-stdlib -classpath "$cp" -d "$tmp/$v.jar" "$tmp/Independente.kt"
  java -Xmx1g -cp "$tmp/$v.jar:$cp" IndependenteKt android-app/app/src/main/assets/strategy13.tsv v21 > "evidencias/v21/reserva-$v.tsv"
done
