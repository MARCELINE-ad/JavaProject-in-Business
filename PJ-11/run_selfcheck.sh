#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
mkdir -p out
find src -name '*.java' > sources.txt
javac --release 17 -encoding UTF-8 -Xlint:all -Werror -d out @sources.txt
rm sources.txt
java -Dfile.encoding=UTF-8 -cp out ru.edu.pr08.SelfCheck "$@"
