@echo off
echo ============================================================================
echo Starting University Microservices Platform (Lab 6 - Eureka + Gateway + CB)
echo   1. Eureka Discovery Server  : http://localhost:8761
echo   2. Course Service           : http://localhost:8083
echo   3. Student Service (+CB)    : http://localhost:8081
echo   4. Professor Service        : http://localhost:8082
echo   5. Grading Service          : http://localhost:8084
echo   6. API Gateway              : http://localhost:8090
echo ============================================================================

start "1. Eureka Discovery Server (8761)" cmd /k "cd discovery-server && if exist mvnw.cmd (.\mvnw.cmd spring-boot:run) else if exist ..\course-service\mvnw.cmd (..\course-service\mvnw.cmd spring-boot:run) else (mvn spring-boot:run)"
echo Waiting 12 seconds for Eureka Server to initialize...
timeout /t 12 /nobreak > nul

start "2. Course Service (8083)" cmd /k "cd course-service && if exist mvnw.cmd (.\mvnw.cmd spring-boot:run) else (mvn spring-boot:run)"
timeout /t 3 /nobreak > nul
start "3. Student Service (8081)" cmd /k "cd student-service && if exist mvnw.cmd (.\mvnw.cmd spring-boot:run) else (mvn spring-boot:run)"
timeout /t 3 /nobreak > nul
start "4. Professor Service (8082)" cmd /k "cd professor-service && if exist mvnw.cmd (.\mvnw.cmd spring-boot:run) else (mvn spring-boot:run)"
timeout /t 3 /nobreak > nul
start "5. Grading Service (8084)" cmd /k "cd grading-service && if exist mvnw.cmd (.\mvnw.cmd spring-boot:run) else (mvn spring-boot:run)"
timeout /t 5 /nobreak > nul

start "6. API Gateway (8090)" cmd /k "cd api-gateway && if exist mvnw.cmd (.\mvnw.cmd spring-boot:run) else if exist ..\course-service\mvnw.cmd (..\course-service\mvnw.cmd spring-boot:run) else (mvn spring-boot:run)"

echo All 6 services are starting! Open http://localhost:8761 to verify Eureka registrations.
pause
