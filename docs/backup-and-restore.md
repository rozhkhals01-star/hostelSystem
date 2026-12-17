# Backup and restore (NFR-08, risk R-09)

**Requirement:** a full backup of the MySQL database every night; a restore must be possible in under 1 hour.

## One-time set-up (on the hostel server)
1. Save the MySQL login once (the password is stored encrypted by MySQL, never in our files):
   ```
   "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql_config_editor" set --login-path=hostel_backup --user=root --password
   ```
2. Test it: run `scripts\backup.bat`. A file appears in the `backups` folder (this folder is not in Git).
3. Schedule it every night at 02:00 (Windows Task Scheduler):
   ```
   schtasks /create /tn "Hostel DB backup" /sc daily /st 02:00 /tr "C:\path\to\project\scripts\backup.bat"
   ```
   On Linux/macOS use `scripts/backup.sh` with cron (see the comment in the script).

The script keeps the last 14 days of backups. Copy the `backups` folder to a second disk or USB drive
every week so that a disk failure does not destroy the backups too.

## Restore (target: under 1 hour)
1. Stop the Hostel Management System.
2. Run `scripts\restore.bat backups\hostel_db_YYYY-MM-DD_HHMM.sql` and type `YES`.
3. Start the system and check the dashboard and the occupancy report.

## Restore test log
Fill this in when the team tests a restore (Sprint 5, NFR-08 acceptance).

| Date | Backup file | Size | Restore time | Checked by | Result |
|---|---|---|---|---|---|
| | | | | | |
