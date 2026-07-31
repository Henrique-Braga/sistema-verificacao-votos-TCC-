@echo off
chcp 65001 > nul
title Sistema de Verificacao de Votos - Iniciando...
echo ================================================================
echo   Sistema de Verificacao de Votos - Secretaria de Conselhos UFU
echo ================================================================
echo.
echo Este atalho abre o sistema automaticamente. Aguarde alguns
echo segundos - duas janelas pretas vao abrir, isso e normal.
echo.
echo NAO FECHE as janelas pretas enquanto estiver usando o sistema.
echo.
echo ----------------------------------------------------------------
echo [1/3] Iniciando o servidor...
echo ----------------------------------------------------------------
start "Sistema de Votos - SERVIDOR (nao feche)" /D "%~dp0backend" cmd /k mvnw.cmd spring-boot:run

echo Aguardando o servidor ficar pronto (20 segundos)...
timeout /t 20 /nobreak > nul

echo ----------------------------------------------------------------
echo [2/3] Iniciando a tela do sistema...
echo ----------------------------------------------------------------
start "Sistema de Votos - TELA (nao feche)" /D "%~dp0frontend" cmd /k npm start

echo Aguardando a tela do sistema compilar (20 segundos)...
timeout /t 20 /nobreak > nul

echo ----------------------------------------------------------------
echo [3/3] Abrindo o sistema no navegador...
echo ----------------------------------------------------------------
start http://localhost:4200

echo.
echo ================================================================
echo  Pronto! O sistema deve abrir sozinho no navegador.
echo  Se nao abrir, acesse manualmente: http://localhost:4200
echo.
echo  Lembre-se: mantenha as duas janelas pretas abertas enquanto
echo  estiver usando o sistema. Esta janela aqui pode ser fechada.
echo ================================================================
echo.
pause
