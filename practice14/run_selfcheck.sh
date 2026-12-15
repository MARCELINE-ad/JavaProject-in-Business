#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")"
mkdir -p build
find src/main/java -name '*.java' -print > build/sources.txt
javac -encoding UTF-8 --release 17 -d build @build/sources.txt
java -Dfile.encoding=UTF-8 -cp build ru.edu.pr11.SelfCheck "$@"
