@echo off
cd /d "%~dp0"
if not exist build mkdir build
javac -encoding UTF-8 --release 17 -d build src\main\java\librarybox\*.java
if errorlevel 1 goto fail
java -cp "build;src\main\resources" librarybox.Main
if not errorlevel 1 exit /b
:fail
echo Please check that JDK 17 or later is installed.
pause