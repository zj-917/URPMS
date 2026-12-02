@echo off
chcp 65001 >nul
title 高校科研项目管理信息系统
setlocal

cd /d "%~dp0"

set "JAVA_EXE=java"
if exist "D:\app\JDK17\bin\java.exe" set "JAVA_EXE=D:\app\JDK17\bin\java.exe"

echo ============================================
echo   高校科研项目管理信息系统
echo ============================================
echo.

echo [1/3] 检查 MySQL 服务 ...
net start | findstr /I "MySQL80" >nul
if errorlevel 1 goto mysql_start
echo       MySQL80 正在运行
goto check_jar

:mysql_start
echo       MySQL80 未运行，正在启动 ...
net start MySQL80 >nul 2>&1
net start | findstr /I "MySQL80" >nul
if errorlevel 1 goto mysql_fail
echo       已启动
goto check_jar

:mysql_fail
echo.
echo   [错误] 无法启动 MySQL80。
echo          请右键本文件 - 以管理员身份运行，或手动执行:  net start MySQL80
echo.
pause
exit /b 1

:check_jar
if not exist "target\urpms.jar" goto build
echo [2/3] 已找到 target\urpms.jar
goto check_port

:build
echo [2/3] 未找到 target\urpms.jar，正在打包 ...
if exist "D:\app\JDK17" set "JAVA_HOME=D:\app\JDK17"
call mvn -DskipTests package
if errorlevel 1 goto build_fail
echo       打包完成
goto check_port

:build_fail
echo   [错误] 打包失败，请检查 JDK17 与 Maven 是否可用。
pause
exit /b 1

:check_port
netstat -ano | findstr ":8080" | findstr "LISTENING" >nul
if not errorlevel 1 goto already
echo [3/3] 启动应用 ...
echo.
echo   访问地址: http://localhost:8080
echo   演示账号: admin / 123456
echo   停止运行: 在本窗口按 Ctrl+C
echo.
start "" cmd /c "timeout /t 4 >nul & start http://localhost:8080"
"%JAVA_EXE%" -jar "target\urpms.jar" --server.port=8080
pause
exit /b 0

:already
echo [3/3] 端口 8080 已被占用，服务可能已在运行，直接打开浏览器
start "" http://localhost:8080
exit /b 0
