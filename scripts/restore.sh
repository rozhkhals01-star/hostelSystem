#!/bin/sh
# NFR-08: restore hostel_db from a backup file. Stop the app first!
set -e
[ -n "$1" ] || { echo "Usage: restore.sh backups/hostel_db_....sql"; exit 1; }
printf "This REPLACES the current hostel_db with %s. Type YES: " "$1"; read OK
[ "$OK" = "YES" ] || exit 1
mysql --login-path=hostel_backup < "$1"
echo "Restore finished."
