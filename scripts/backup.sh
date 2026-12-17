#!/bin/sh
# NFR-08: full backup of hostel_db (Linux / macOS). Schedule with cron, e.g.:
#   0 2 * * * /path/to/project/scripts/backup.sh
# One-time: mysql_config_editor set --login-path=hostel_backup --user=root --password
set -e
cd "$(dirname "$0")/.."
mkdir -p backups
FILE="backups/hostel_db_$(date +%Y-%m-%d_%H%M).sql"
mysqldump --login-path=hostel_backup --single-transaction --databases hostel_db --result-file="$FILE"
echo "Backup written to $FILE"
find backups -name 'hostel_db_*.sql' -mtime +14 -delete
