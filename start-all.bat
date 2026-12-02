@echo off
echo ========================================================
echo Starting all 4 University Microservices (Ports 8081-8084)
echo ========================================================

if defined JAVA_HOME (
    if not exist "%JAVA_HOME%\bin\java.exe" (
        echo ERROR: JAVA_HOME does not point to a valid JDK installation.
        exit /b 1
    )
    set "PATH=%JAVA_HOME%\bin;%PATH%"
)

for /f "tokens=3" %%V in ('java -version 2^>^&1 ^| findstr /i "version"') do set "JAVA_VERSION=%%~V"
if not defined JAVA_VERSION (
    echo ERROR: Java could not be found. Install JDK 25 and set JAVA_HOME or PATH.
    exit /b 1
)
set "JAVA_MAJOR=%JAVA_VERSION:~0,2%"
if "%JAVA_MAJOR%"=="25" goto java_ok

rem Prefer an installed Temurin 25 JDK if JAVA_HOME still points to an older JDK.
for /d %%J in ("%ProgramFiles%\Eclipse Adoptium\jdk-25*") do if exist "%%~fJ\bin\java.exe" set "JAVA_HOME=%%~fJ"
if not defined JAVA_HOME goto java_error
set "PATH=%JAVA_HOME%\bin;%PATH%"
set "JAVA_VERSION="
for /f "tokens=3" %%V in ('java -version 2^>^&1 ^| findstr /i "version"') do set "JAVA_VERSION=%%~V"
set "JAVA_MAJOR=%JAVA_VERSION:~0,2%"
if "%JAVA_MAJOR%"=="25" goto java_ok

:java_error
echo ERROR: Java 25 is required; found Java %JAVA_VERSION%.
echo Install JDK 25 and set JAVA_HOME or PATH.
exit /b 1

:java_ok

start "Course Service (8083)" cmd /k "cd course-service && .\mvnw.cmd spring-boot:run"
timeout /t 3 /nobreak > nul
start "Student Service (8081)" cmd /k "cd student-service && .\mvnw.cmd spring-boot:run"
timeout /t 2 /nobreak > nul
start "Professor Service (8082)" cmd /k "cd professor-service && .\mvnw.cmd spring-boot:run"
timeout /t 2 /nobreak > nul
start "Grading Service (8084)" cmd /k "cd grading-service && .\mvnw.cmd spring-boot:run"

echo All 4 microservices are starting in separate terminals!
pause
