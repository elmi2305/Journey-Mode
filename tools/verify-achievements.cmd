@echo off
setlocal
set "REPO_ROOT=%~dp0.."
if not defined JAVA_HOME (
    for /d %%D in ("C:\Program Files\Eclipse Adoptium\jdk-17*") do set "JAVA_HOME=%%D"
)
if exist "%JAVA_HOME%\bin\java.exe" (
    set "PATH=%JAVA_HOME%\bin;%PATH%"
)
pushd "%REPO_ROOT%"
call gradlew.bat verifyAchievements --console=plain %*
set "RC=%ERRORLEVEL%"
popd
exit /b %RC%
