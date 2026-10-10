@echo off
setlocal enabledelayedexpansion

set "MAVEN_VERSION=3.9.9"
set "MAVEN_URL=https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/%MAVEN_VERSION%/apache-maven-%MAVEN_VERSION%-bin.zip"
set "M2_WRAPPER_DIR=%USERPROFILE%\.m2\wrapper\dists\apache-maven-%MAVEN_VERSION%"
set "MVN_CMD=%M2_WRAPPER_DIR%\apache-maven-%MAVEN_VERSION%\bin\mvn.cmd"

if not exist "%MVN_CMD%" (
    echo [mvnw] Downloading Apache Maven %MAVEN_VERSION%...
    if not exist "%M2_WRAPPER_DIR%" mkdir "%M2_WRAPPER_DIR%"
    powershell -NoProfile -ExecutionPolicy Bypass -Command ^
        "$zip = '%M2_WRAPPER_DIR%\maven.zip'; " ^
        "Invoke-WebRequest -Uri '%MAVEN_URL%' -OutFile $zip; " ^
        "Expand-Archive -Path $zip -DestinationPath '%M2_WRAPPER_DIR%' -Force; " ^
        "Remove-Item $zip -Force"
    if errorlevel 1 (
        echo [mvnw] Failed to download Maven %MAVEN_VERSION%.
        exit /b 1
    )
)

call "%MVN_CMD%" %*
exit /b %ERRORLEVEL%
