@echo off
setlocal
set APP_HOME=%~dp0
set GRADLE_VERSION=8.11.1
set DIST_NAME=gradle-%GRADLE_VERSION%-bin
set DIST_DIR=%USERPROFILE%\.gradle\wrapper\dists\%DIST_NAME%
set GRADLE_BIN=%DIST_DIR%\gradle-%GRADLE_VERSION%\bin\gradle.bat
if not exist "%GRADLE_BIN%" (
  echo Please run this project on AndroidIDE or install Gradle %GRADLE_VERSION% on Windows.
  exit /b 1
)
call "%GRADLE_BIN%" -p "%APP_HOME%" %*
