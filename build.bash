#!/bin/bash
rm -rf target
mkdir -p target/classes
javac -source 8 -target 8 -Xlint:-options -encoding UTF-8 -cp "lib/original-project-hephaestus-1.0.0.jar:lib/gson-2.8.9.jar" -d target/classes $(find src/main/java -name '*.java')
(cd target/classes && jar xf ../../lib/gson-2.8.9.jar)
cp -r src/main/resources/. target/classes/
cp -r LICENSE.txt target/classes/
jar cf target/XPortal-1.0.4.jar -C target/classes .
echo "Built XPortal-1.0.4.jar"
