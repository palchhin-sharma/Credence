@echo off
rem compiles and runs Credence (needs JDK and the MySQL jar inside lib folder)
if not exist out mkdir out
dir /s /b src\*.java > sources.txt
javac -cp "lib/*" -d out @sources.txt
del sources.txt
java -cp "out;lib/*" credence.Main
pause
