#!/bin/sh
set -e
cd "$(dirname "$0")"
mkdir -p out/test
javac --release 8 -encoding UTF-8 -Xlint:-options -d out/test src/uz/tv/home/Namoz.java src/uz/tv/home/Uz.java src/uz/tv/home/Fon.java test/Check.java
java -cp out/test Check test
