@echo off
setlocal
set "ERRORLEVEL="
py.exe -3 -I -B "%~dp0height.py" status
set "result=%errorlevel%"
if not "%result%"=="0" goto done

choice /c 012 /n /m "0 Exit  1 Restore 36px  2 Apply 0px: "
if errorlevel 4 goto choice_error
if errorlevel 3 goto apply
if errorlevel 2 goto restore
goto done

:apply
py.exe -3 -I -B "%~dp0height.py" apply
set "result=%errorlevel%"
goto done

:restore
py.exe -3 -I -B "%~dp0height.py" restore
set "result=%errorlevel%"
goto done

:choice_error
set "result=1"

:done
pause
exit /b %result%
