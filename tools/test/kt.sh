#!/bin/bash
# 用機器上現成的 Kotlin 2.0.21（Gradle 附的）編譯純邏輯的檔案：kt.sh 輸出資料夾 檔案…
L=/opt/gradle-8.14.3/lib; OUT=$1; shift
CP=$(ls $L/kotlin-compiler-embeddable-2.0.21.jar $L/kotlin-stdlib-2.0.21.jar $L/kotlin-script-runtime-2.0.21.jar $L/kotlin-reflect-2.0.21.jar $L/kotlin-daemon-embeddable-2.0.21.jar $L/kotlinx-coroutines-core-jvm-1.6.4.jar $L/trove4j*.jar $L/annotations-24*.jar | tr '\n' ':')
LIB=$L/kotlin-stdlib-2.0.21.jar:$L/kotlinx-coroutines-core-jvm-1.6.4.jar:$L/kotlinx-serialization-core-jvm-1.6.2.jar:$L/kotlinx-serialization-json-jvm-1.6.2.jar
java -cp "$CP" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler "$@" -no-stdlib -no-reflect -nowarn -cp "$LIB" -d "$OUT" 2>&1 | grep -v "Picked up"
