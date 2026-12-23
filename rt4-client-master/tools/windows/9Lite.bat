@echo off
rem 9Lite launcher (Windows payload). Runs the shell with the bundled JRE 11.
setlocal EnableDelayedExpansion

set "APP=%~dp0"
if "%APP:~-1%"=="\" set "APP=%APP:~0,-1%"

if not defined NINE_LITE_DATA_DIR set "NINE_LITE_DATA_DIR=%USERPROFILE%\.9lite"
if not exist "%NINE_LITE_DATA_DIR%" mkdir "%NINE_LITE_DATA_DIR%"
if not exist "%NINE_LITE_DATA_DIR%\config.json" (
	copy /Y "%APP%\resources\config.json" "%NINE_LITE_DATA_DIR%\config.json" >nul
	rem Fresh data folder: the shell asks which server to use on the next start.
	type nul > "%NINE_LITE_DATA_DIR%\9lite-first-run"
)
if not exist "%NINE_LITE_DATA_DIR%\xteas.json" copy /Y "%APP%\resources\xteas.json" "%NINE_LITE_DATA_DIR%\xteas.json" >nul

rem The client reads config.json and writes 9lite-config.json in its working
rem directory, so run from the writable data directory.
set "NINE_LITE_HOME=%APP%\resources"
set "APPDIR=%APP%"
cd /d "%NINE_LITE_DATA_DIR%"

rem -D options belong to the JVM, not to the app. Pass them through
rem JAVA_TOOL_OPTIONS, the same way the Linux launcher does.
set "JVM_ARGS="
for %%A in (%*) do (
	set "ARG=%%~A"
	if "!ARG:~0,2!"=="-D" set "JVM_ARGS=!JVM_ARGS! !ARG!"
)
if defined JVM_ARGS set "JAVA_TOOL_OPTIONS=!JAVA_TOOL_OPTIONS! !JVM_ARGS!"

"%APP%\jre\bin\java.exe" -cp "%APP%\lib\*" net.runelite.client.LiteUI %*
endlocal
