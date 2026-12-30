@echo off
setlocal
cd /d "%~dp0"
if errorlevel 1 (
    echo Could not switch to the project folder.
    exit /b 1
)

if not defined SPRING_DATASOURCE_PASSWORD (
    for /f "usebackq delims=" %%P in (`powershell.exe -NoProfile -Command "$secure = Read-Host 'Enter the MySQL database password' -AsSecureString; [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure))"`) do set "SPRING_DATASOURCE_PASSWORD=%%P"
)

if defined ADMIN_EMAIL (
    if not defined ADMIN_PASSWORD (
        for /f "usebackq delims=" %%P in (`powershell.exe -NoProfile -Command "$secure = Read-Host 'Enter the administrator bootstrap password' -AsSecureString; [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure))"`) do set "ADMIN_PASSWORD=%%P"
    )
)

call mvn -f pom.xml -DskipTests package
if errorlevel 1 (
    echo Backend packaging failed. Fix the Maven error above and run this script again.
    exit /b 1
)

if not exist "target\bank-management-system-1.0.0-SNAPSHOT.jar" (
    echo Maven finished but the executable backend JAR was not created.
    exit /b 1
)

java -jar "target\bank-management-system-1.0.0-SNAPSHOT.jar"
exit /b %ERRORLEVEL%
