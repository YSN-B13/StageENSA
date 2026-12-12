@echo off
setlocal EnableDelayedExpansion

REM Wrapper portable Apache Ant pour StageENSA (Windows)
REM Ne modifie aucune variable d'environnement globale du syst????me.

if "%JAVA_HOME%"=="" (
    for /f "delims=" %%J in ('where javac 2^>nul') do (
        if "!JAVA_HOME!"=="" (
            for %%D in ("%%~dpJ..") do set "JAVA_HOME=%%~fD"
        )
    )
)
if "%JAVA_HOME%"=="" (
    for /d %%D in ("%ProgramFiles%\Java\jdk-25*") do (
        if exist "%%D\bin\javac.exe" set "JAVA_HOME=%%D"
    )
)

set "ANT_EXE="
if not "%ANT_HOME%"=="" (
    if exist "%ANT_HOME%\bin\ant.bat" set "ANT_EXE=%ANT_HOME%\bin\ant.bat"
)
if "%ANT_EXE%"=="" (
    for /f "delims=" %%A in ('where ant.bat 2^>nul') do (
        if "!ANT_EXE!"=="" set "ANT_EXE=%%A"
    )
)
if "%ANT_EXE%"=="" (
    for /d %%D in ("%USERPROFILE%\.p2\pool\plugins\org.apache.ant_*") do (
        if exist "%%D\bin\ant.bat" set "ANT_EXE=%%D\bin\ant.bat"
    )
)

if "%ANT_EXE%"=="" (
    echo [ERREUR] Apache Ant introuvable. Definir ANT_HOME ou installer Ant dans le PATH / Eclipse .p2. >&2
    exit /b 1
)

call "%ANT_EXE%" %*
exit /b %ERRORLEVEL%
