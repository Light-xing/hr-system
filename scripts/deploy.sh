#!/usr/bin/env bash
# deploy.sh —— 前端构建、Maven 打包、部署 WAR 到 Tomcat 并等待应用就绪
set -euo pipefail
cd "$(dirname "$0")/.."
source scripts/env.sh

FONT_SRC=/c/Windows/Fonts/simhei.ttf
FONT_DEST=src/main/resources/fonts/simhei.ttf

# 1. 中文字体（PDF 导出使用）
if [ ! -f "$FONT_DEST" ]; then
  echo "正在拷贝中文字体 simhei.ttf ..."
  mkdir -p "$(dirname "$FONT_DEST")"
  cp "$FONT_SRC" "$FONT_DEST"
fi

# 2. 前端构建（若存在）
if [ -f frontend/package.json ]; then
  echo "正在构建前端 ..."
  (cd frontend && npm run build)
fi

# 3. 后端打包
echo "正在打包 WAR ..."
mvn -q -DskipTests package

# 4. 停止 Tomcat、替换应用、重新启动
tomcat_stop
rm -rf "$CATALINA_HOME/webapps/hr" "$CATALINA_HOME/webapps/hr.war"
cp target/hr.war "$CATALINA_HOME/webapps/"
tomcat_start

# 5. 等待应用登录页就绪
echo "正在等待应用启动 ..."
code=""
for i in $(seq 1 60); do
  code="$(curl -s -o /dev/null -w '%{http_code}' --max-time 2 http://localhost:8080/hr/login || true)"
  if [ "$code" = "200" ]; then
    echo "部署完成：http://localhost:8080/hr/login 已返回 200"
    exit 0
  fi
  sleep 1
done

echo "错误：http://localhost:8080/hr/login 未在 60 秒内返回 200（最后状态码：${code:-无}）" >&2
exit 1
