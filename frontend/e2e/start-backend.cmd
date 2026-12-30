@echo off
setlocal
for %%I in ("%~dp0..\..") do set "PROJECT_ROOT=%%~sI"
cd /d "%PROJECT_ROOT%"

set "SPRING_DATASOURCE_URL=jdbc:h2:mem:banktest;MODE=MySQL;DB_CLOSE_DELAY=-1"
set "SPRING_DATASOURCE_DRIVER_CLASS_NAME=org.h2.Driver"
set "SPRING_DATASOURCE_USERNAME=sa"
set "SPRING_DATASOURCE_PASSWORD="
set "SPRING_JPA_HIBERNATE_DDL_AUTO=create-drop"
set "DB_SCHEMA_INIT_MODE=never"
set "ADMIN_EMAIL=admin@test.invalid"
set "ADMIN_PASSWORD=Test-Admin-Password-12!"
set "APP_CORS_ALLOWED_ORIGINS=http://127.0.0.1:5173,http://127.0.0.1:5174"
set "COOKIE_SECURE=false"
set "MAIL_HEALTH_ENABLED=false"
set "APP_EXPOSE_DEV_RESET_TOKEN=true"
set "APP_RATE_LIMIT_ENABLED=true"

mvn -f pom.xml -Dspring-boot.run.useTestClasspath=true spring-boot:run
exit /b %ERRORLEVEL%
