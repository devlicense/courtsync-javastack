@REM ----------------------------------------------------------------------------
@REM Maven Wrapper (minimal) — delegates to system Maven if present.
@REM For full parity, run `mvn -N wrapper:wrapper` in this directory.
@REM ----------------------------------------------------------------------------
@echo off
where mvn >nul 2>nul
if %ERRORLEVEL%==0 (
  mvn %*
) else (
  echo Maven is not installed. Install Maven 3.9+ or run 'mvn -N wrapper:wrapper' to generate the full wrapper.
  exit /b 1
)
