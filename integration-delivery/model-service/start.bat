@echo off
setlocal
cd /d "%~dp0"
if not exist .env copy .env.example .env
if exist .venv\Scripts\python.exe goto deps
py -3.12 -m venv .venv
if errorlevel 1 python -m venv .venv
:deps
if not exist .venv\Scripts\python.exe goto fail
.venv\Scripts\python.exe -c "import sys; assert sys.version_info[:2]==(3,12)"
if errorlevel 1 goto fail
if exist .venv\ready goto run
.venv\Scripts\python.exe -m pip install -r requirements.txt
if errorlevel 1 goto fail
echo ok>.venv\ready
:run
echo http://127.0.0.1:8000/health
.venv\Scripts\python.exe -m uvicorn main:app --host 127.0.0.1 --port 8000
pause
exit /b
:fail
echo Check Python 3.12 and pip installation.
pause
