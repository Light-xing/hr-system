#!/usr/bin/env bash
# env.sh —— 公共环境变量与 Tomcat 控制函数（只被其他脚本 source）

export MAVEN_HOME=/g/Maven/apache-maven-3.9.16
export MYSQL_BIN=/g/MySQL/mysql-8.0.46-winx64/bin
export CATALINA_HOME=/g/Tomcat/apache-tomcat-10.1.61
export CATALINA_HOME_WIN='G:\Tomcat\apache-tomcat-10.1.61'
export DB_NAME=hr_system DB_USER=hr_app DB_PASS=HrApp_2026 DB_HOST=127.0.0.1
export PATH="$MAVEN_HOME/bin:$MYSQL_BIN:$PATH"
# 让 javac / Maven 输出英文，避免 GBK 中文在 Git Bash 里显示成乱码
export MAVEN_OPTS="-Duser.language=en -Duser.country=US -Dfile.encoding=UTF-8"

# 调用 Tomcat 的 bat 脚本。注意：startup.bat / shutdown.bat 只会按“当前目录”猜测 CATALINA_HOME，
# 从工程目录调用会报 “The CATALINA_HOME environment variable is not defined correctly”，
# 所以显式传入 Windows 形式的 CATALINA_HOME。输出必须重定向到 /dev/null，不能接管道，
# 否则 Tomcat 子进程继承管道句柄，命令会一直挂起。
tomcat_bat() {
  CATALINA_HOME="$CATALINA_HOME_WIN" cmd //c "$CATALINA_HOME_WIN\\bin\\$1" >/dev/null 2>&1
}

# 停止 Tomcat：若 8080 可连则调用 shutdown.bat，并最多等待 30 秒
tomcat_stop() {
  if curl -s -o /dev/null --max-time 2 http://localhost:8080/; then
    tomcat_bat shutdown.bat
    local i=0
    while curl -s -o /dev/null --max-time 2 http://localhost:8080/; do
      sleep 1
      i=$((i + 1))
      if [ "$i" -ge 30 ]; then
        echo "警告：Tomcat 未能在 30 秒内停止（8080 仍可连接）" >&2
        return 1
      fi
    done
    echo "Tomcat 已停止"
  else
    echo "Tomcat 未在运行，跳过停止"
  fi
}

# 启动 Tomcat：调用 startup.bat，并最多等待 60 秒直到首页返回 200
tomcat_start() {
  tomcat_bat startup.bat
  local i=0
  local code
  while :; do
    code="$(curl -s -o /dev/null -w '%{http_code}' --max-time 2 http://localhost:8080/ || true)"
    if [ "$code" = "200" ]; then
      echo "Tomcat 已启动"
      return 0
    fi
    sleep 1
    i=$((i + 1))
    if [ "$i" -ge 60 ]; then
      echo "错误：Tomcat 未能在 60 秒内启动（最后状态码：${code:-无}）" >&2
      return 1
    fi
  done
}
