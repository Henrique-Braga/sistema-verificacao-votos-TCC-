@echo off
REM ---------------------------------------------------------------------------
REM Wrapper simples para rodar o Maven no Windows sem precisar instala-lo
REM separadamente.
REM
REM NOTA: este NAO e' o script oficial "Apache Maven Wrapper" (gerado por
REM `mvn wrapper:wrapper`) - e' uma versao simplificada, escrita a mao, que faz
REM a mesma coisa: usa o "mvn" do PATH se ja existir; senao baixa e usa uma
REM copia local do Maven. Se preferir, ignore este arquivo e instale o Maven
REM normalmente: https://maven.apache.org/install.html
REM ---------------------------------------------------------------------------
setlocal enabledelayedexpansion

set MAVEN_VERSION=3.9.9
set SCRIPT_DIR=%~dp0
set WRAPPER_DIR=%SCRIPT_DIR%.mvn\wrapper
set MAVEN_HOME_LOCAL=%WRAPPER_DIR%\apache-maven-%MAVEN_VERSION%
set DIST_URL=https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/%MAVEN_VERSION%/apache-maven-%MAVEN_VERSION%-bin.zip

where mvn >nul 2>nul
if %ERRORLEVEL% == 0 (
    mvn %*
    exit /b %ERRORLEVEL%
)

if not exist "%MAVEN_HOME_LOCAL%\bin\mvn.cmd" (
    echo [mvnw] Comando 'mvn' nao encontrado no PATH.
    echo [mvnw] Baixando Apache Maven %MAVEN_VERSION% em %WRAPPER_DIR% ...
    if not exist "%WRAPPER_DIR%" mkdir "%WRAPPER_DIR%"

    powershell -NoProfile -ExecutionPolicy Bypass -Command "Invoke-WebRequest -Uri '%DIST_URL%' -OutFile '%WRAPPER_DIR%\maven-download.zip'"
    if errorlevel 1 (
        echo [mvnw] Erro ao baixar o Maven. Instale manualmente: https://maven.apache.org/install.html
        exit /b 1
    )

    powershell -NoProfile -ExecutionPolicy Bypass -Command "Expand-Archive -Path '%WRAPPER_DIR%\maven-download.zip' -DestinationPath '%WRAPPER_DIR%' -Force"
    del "%WRAPPER_DIR%\maven-download.zip"
    echo [mvnw] Maven %MAVEN_VERSION% pronto em %MAVEN_HOME_LOCAL%
)

"%MAVEN_HOME_LOCAL%\bin\mvn.cmd" %*
exit /b %ERRORLEVEL%
