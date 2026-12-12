#!/usr/bin/env bash
set -euo pipefail

ARCHIVO="${1:?Indica el archivo de respaldo}"
read -r -p "Se reemplazarán los datos actuales con $ARCHIVO. ¿Continuar? (s/N) " RESPUESTA
[[ "$RESPUESTA" == "s" || "$RESPUESTA" == "S" ]] || exit 1

gunzip -c "$ARCHIVO" | docker compose exec -T mysql sh -c 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE"'
echo "Restauración terminada. Reinicia la aplicación: docker compose restart app"
