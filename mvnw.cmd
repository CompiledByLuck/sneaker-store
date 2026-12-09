
@echo off
setlocal

set "MAVEN_VERSION=3.9.9"
set "CACHE_DIR=%USERPROFILE%\.m2\wrapper\dists\apache-maven-%MAVEN_VERSION%"
set "MAVEN_HOME=%CACHE_DIR%\apache-maven-%MAVEN_VERSION%"
set "MAVEN_EXE=%MAVEN_HOME%\bin\mvn.cmd"

if exist "%MAVEN_EXE%" goto run_maven

if not exist "%CACHE_DIR%" mkdir "%CACHE_DIR%"

echo Downloading Apache Maven %MAVEN_VERSION%...

powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference='Stop'; $cache='%CACHE_DIR%'; $zip=$cache+'\apache-maven-%MAVEN_VERSION%-bin.zip'; Invoke-WebRequest -Uri 'https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/%MAVEN_VERSION%/apache-maven-%MAVEN_VERSION%-bin.zip' -OutFile $zip; Expand-Archive -LiteralPath $zip -DestinationPath $cache -Force; Remove-Item $zip -Force"

if errorlevel 1 goto download_failed

:run_maven
if not exist "%MAVEN_EXE%" goto download_failed

call "%MAVEN_EXE%" %*
exit /b %ERRORLEVEL%

:download_failed
echo Failed to download or locate Maven.
exit /b 1
