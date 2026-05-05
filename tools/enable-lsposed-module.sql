BEGIN TRANSACTION;

UPDATE modules
SET enabled = 1,
    auto_include = 0
WHERE module_pkg_name = 'dev.diogo.notificationchannelcollapse';

INSERT OR IGNORE INTO scope (mid, app_pkg_name, user_id)
SELECT mid, 'android', 0
FROM modules
WHERE module_pkg_name = 'dev.diogo.notificationchannelcollapse';

INSERT OR IGNORE INTO scope (mid, app_pkg_name, user_id)
SELECT mid, 'com.android.settings', 0
FROM modules
WHERE module_pkg_name = 'dev.diogo.notificationchannelcollapse';

INSERT OR IGNORE INTO scope (mid, app_pkg_name, user_id)
SELECT mid, 'com.android.systemui', 0
FROM modules
WHERE module_pkg_name = 'dev.diogo.notificationchannelcollapse';

COMMIT;
