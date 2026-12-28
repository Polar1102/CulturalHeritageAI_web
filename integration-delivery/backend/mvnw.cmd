@echo off
setlocal
set "MAVEN_HOME=%~dp0maven\apache-maven-3.9.9"
if exist "%MAVEN_HOME%\bin\mvn.cmd" (
  call "%MAVEN_HOME%\bin\mvn.cmd" %*
  exit /b
)
set "MAVEN_HOME="
where mvn.cmd >nul 2>&1
if errorlevel 1 (
  echo Install Apache Maven 3.9 and add its bin directory to PATH.
  exit /b 1
)
call mvn.cmd %*
