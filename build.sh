#!/bin/sh
set -eu
cd "$(dirname "$0")"
mkdir -p out
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -source 21 -target 21 --module-path lib/linux --add-modules javafx.controls -d out src/api/*.java src/server/*.java src/client/*.java
cp src/client/theme.css out/client/
