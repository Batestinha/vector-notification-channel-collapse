#!/system/bin/sh
set -eu

DB=/data/adb/lspd/config/modules_config.db
MODULE=dev.diogo.notificationchannelcollapse
SCOPES="android com.android.settings com.android.systemui"

{
    echo "BEGIN TRANSACTION;"
    echo "UPDATE modules SET enabled = 1, auto_include = 0 WHERE module_pkg_name = '$MODULE';"

    cmd user list | sed -n 's/.*UserInfo{\([0-9][0-9]*\):.*/\1/p' | while read -r user_id; do
        for scope in $SCOPES; do
            echo "INSERT OR IGNORE INTO scope (mid, app_pkg_name, user_id)"
            echo "SELECT mid, '$scope', $user_id FROM modules WHERE module_pkg_name = '$MODULE';"
        done
    done

    echo "COMMIT;"
} | sqlite3 "$DB"
