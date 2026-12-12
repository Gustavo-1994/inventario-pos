# Respaldo de la base de datos

El respaldo incluye los datos y los procedimientos almacenados.

## Crear un respaldo

```bash
./scripts/respaldo.sh
```

Se guarda en `respaldos/` con la fecha en el nombre. Los respaldos con más de 15 días se borran solos; para cambiar el plazo usa `DIAS_RETENCION=30 ./scripts/respaldo.sh`.

Para hacerlo todos los días a las 10:30 p. m., agrega esta línea con `crontab -e`:

```
30 22 * * * cd /ruta/inventario-pos && ./scripts/respaldo.sh >> respaldos/respaldo.log 2>&1
```

Copia también la carpeta `respaldos/` a otro lugar (Drive, otro equipo o un disco externo).

## Restaurar

```bash
./scripts/restaurar.sh respaldos/inventario_20261119_223000.sql.gz
docker compose restart app
```
