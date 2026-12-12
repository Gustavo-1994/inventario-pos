#!/usr/bin/env bash
set -euo pipefail

DIAS_RETENCION="${DIAS_RETENCION:-15}"
DESTINO="$(dirname "$0")/../respaldos"
ARCHIVO="inventario_$(date +%Y%m%d_%H%M%S).sql.gz"
mkdir -p "$DESTINO"

docker compose exec -T mysql sh -c \
  'exec mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" --single-transaction --routines --triggers --events "$MYSQL_DATABASE"' \
  | gzip > "$DESTINO/$ARCHIVO"

find "$DESTINO" -name 'inventario_*.sql.gz' -mtime +"$DIAS_RETENCION" -delete
echo "Respaldo creado: respaldos/$ARCHIVO"
