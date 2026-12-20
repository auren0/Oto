@echo off
setlocal

rem The desktop app loads the helper from <resources>\windows\metro-wv2-helper.exe;
rem during development that is desktopApp\src\desktopMain\resources\windows (see LoginDialog.kt).
cd /d "%~dp0"
set "DEST=%~dp0..\desktopApp\src\desktopMain\resources\windows"

echo [1/3] Cleaning previous builds...
if exist bin rmdir /s /q bin
if exist obj rmdir /s /q obj

echo [2/3] Publishing Metro WebView2 Helper (Standalone)...
if not exist "%DEST%" mkdir "%DEST%"
if errorlevel 1 (
    echo.
    echo ERROR: Could not create "%DEST%".
    exit /b 1
)

rem --output avoids guessing bin\Release\<target framework>\...\publish, which changes with the SDK.
dotnet publish metro-wv2-helper.csproj -c Release -r win-x64 --self-contained true --output "%DEST%" /p:PublishSingleFile=true /p:IncludeNativeLibrariesForSelfExtract=true /p:DebugType=None /p:DebugSymbols=false /p:PublishReadyToRun=true
if errorlevel 1 (
    echo.
    echo ERROR: Build failed!
    exit /b 1
)

echo [3/3] Verifying the deployed helper...
if not exist "%DEST%\metro-wv2-helper.exe" (
    echo.
    echo ERROR: "%DEST%\metro-wv2-helper.exe" was not produced.
    exit /b 1
)

echo.
echo SUCCESS: Helper deployed to %DEST%\metro-wv2-helper.exe
exit /b 0
