@echo off
rem compiles and runs the automatic test cases (no MySQL needed)
if not exist out mkdir out
dir /s /b src\*.java test\*.java > sources.txt
javac -cp "lib/*" -d out @sources.txt
del sources.txt
java -cp "out;lib/*" credence.TestRunner
pause
