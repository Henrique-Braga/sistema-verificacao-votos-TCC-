@echo off
chcp 65001 > nul
title Sistema de Verificacao de Votos - Parando...
echo Parando o Sistema de Verificacao de Votos...
echo.

taskkill /FI "WINDOWTITLE eq Sistema de Votos - SERVIDOR*" /T /F >nul 2>&1
taskkill /FI "WINDOWTITLE eq Sistema de Votos - TELA*" /T /F >nul 2>&1

echo Sistema parado. Pode fechar esta janela.
echo (Se alguma janela preta ainda estiver aberta, pode fecha-la normalmente.)
echo.
pause
