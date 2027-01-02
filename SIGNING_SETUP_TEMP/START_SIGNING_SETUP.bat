@echo off
title FetchUp Release Signing Setup
echo.
echo ====================================================
echo   FetchUp Release Signing Key Setup (Windows)
echo ====================================================
echo.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0setup-signing.ps1"
echo.
pause
