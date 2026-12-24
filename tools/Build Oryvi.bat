@echo off
title Oryvi builder - close this window to stop
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0watch.ps1" %*
pause
