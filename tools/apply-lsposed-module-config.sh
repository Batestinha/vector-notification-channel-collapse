#!/system/bin/sh
set -eu

sqlite3 /data/adb/lspd/config/modules_config.db < /data/local/tmp/enable-lsposed-module.sql
