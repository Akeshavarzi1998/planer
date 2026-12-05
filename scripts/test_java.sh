#!/usr/bin/env bash
set -euo pipefail

project_root="$(cd "$(dirname "$0")/.." && pwd -P)"
ecj="$project_root/tools/ecj-3.40.0.jar"
android_jar="$project_root/tools/android-sdk/platforms/android-34/android.jar"
test_output="$project_root/build/test-classes"
android_output="$project_root/build/android-classes"

test -f "$ecj"
test -f "$android_jar"

rm -rf "$test_output" "$android_output"
mkdir -p "$test_output" "$android_output"

java -jar "$ecj" -1.8 -proc:none -d "$test_output" \
  "$project_root/app/src/main/java/com/local/persianplanner/IsoTimeParser.java" \
  "$project_root/tests/IsoTimeParserTest.java"
java -cp "$test_output" IsoTimeParserTest

mapfile -t java_sources < <(find "$project_root/app/src/main/java" -type f -name '*.java' -print | sort)
java -jar "$ecj" -1.8 -proc:none -classpath "$android_jar" -d "$android_output" "${java_sources[@]}"

printf '%s\n' "Java tests and Android source compilation passed"
