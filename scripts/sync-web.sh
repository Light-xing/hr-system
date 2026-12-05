#!/usr/bin/env bash
# sync-web.sh —— 把 JSP、标签文件与静态资源同步到已部署的 Tomcat 应用目录
# （Git Bash 没有 rsync，用 cp -r 实现）
set -euo pipefail
cd "$(dirname "$0")/.."
source scripts/env.sh

APP_DIR="$CATALINA_HOME/webapps/hr"

if [ ! -d "$APP_DIR" ]; then
  echo "请先运行 scripts/deploy.sh" >&2
  exit 1
fi

copy_dir() {
  local src="$1" dest="$2"
  if [ -d "$src" ]; then
    mkdir -p "$dest"
    cp -r "$src/." "$dest/"
  fi
}

copy_dir src/main/webapp/WEB-INF/jsp "$APP_DIR/WEB-INF/jsp"
copy_dir src/main/webapp/WEB-INF/tags "$APP_DIR/WEB-INF/tags"
copy_dir src/main/webapp/static "$APP_DIR/static"

echo "已同步 JSP、标签与静态资源到 $APP_DIR"
