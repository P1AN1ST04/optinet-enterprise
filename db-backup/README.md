# Backup de la base de datos — OptiNetDB

| Archivo | Contenido |
| --- | --- |
| `OptiNetDB.bak` | Backup nativo de SQL Server 2022 de la versión final de la base de datos |
| `scripts/01_ddl.sql` | Creación de la BD, tablas, PK, FK y restricciones |
| `scripts/02_sp_triggers.sql` | Procedimientos almacenados y triggers de auditoría |
| `scripts/03_seed.sql` | Datos de prueba (más de 500 estaciones base) |

## Restaurar

```sql
RESTORE DATABASE OptiNetDB
FROM DISK = 'C:\ruta\a\optinet-enterprise\db-backup\OptiNetDB.bak'
WITH REPLACE;
```

Responsables: Michel Portocarrero (scripts SQL) y Segundo Condezo (backup .bak y prueba de restauración).
