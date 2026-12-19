#!/usr/bin/env sh
# Nightly DB backup for the VM deployment. Add to crontab:
#   0 2 * * * cd /home/ubuntu/pawcare-platform && sh deploy/backup.sh >> backups/backup.log 2>&1
set -e
STAMP=$(date +%Y%m%d-%H%M)
docker compose -f docker-compose.prod.yml exec -T db pg_dump -U pawcare -d pawcare -Fc -f /backups/pawcare-$STAMP.dump
# keep the last 14 backups
ls -1t backups/pawcare-*.dump 2>/dev/null | tail -n +15 | xargs -r rm --
echo "backup ok $STAMP"
