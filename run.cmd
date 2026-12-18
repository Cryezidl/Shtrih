@echo off
setlocal
cd /d "%~dp0"
if not defined SHTRIH_PYTHON (
  if exist build\python\python.exe (set "SHTRIH_PYTHON=build\python\python.exe") else (set "SHTRIH_PYTHON=python")
)
"%SHTRIH_PYTHON%" -c "import sys,sqlite3;assert sys.version_info >= (3,10)" || (
  echo Python 3.10+ required. Set SHTRIH_PYTHON to python.exe path.
  pause
  exit /b 1
)
javac -encoding UTF-8 -d build src\*.java || (pause & exit /b 1)
java "-Dpython=%SHTRIH_PYTHON%" -cp build Shtrih
