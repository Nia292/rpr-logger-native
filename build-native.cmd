@echo off
rem Builds the Windows native exe (build\rpr-logger-1-runner.exe).
rem Needs GraalVM CE 25 (GRAALVM_HOME) and Visual Studio 2022 Build Tools with the C++ workload.
rem native-image finds Visual Studio itself; if that fails, run this from the
rem "x64 Native Tools Command Prompt for VS 2022".
if not defined GRAALVM_HOME (
    echo GRAALVM_HOME is not set. Point it at a GraalVM CE 25 installation.
    exit /b 1
)
set "JAVA_HOME=%GRAALVM_HOME%"
call "%~dp0gradlew.bat" build -Dquarkus.native.enabled=true -Dquarkus.package.jar.enabled=false %*
