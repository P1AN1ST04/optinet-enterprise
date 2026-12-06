# Backup de la base de datos — OptiNetDB

| Archivo | Contenido |
| --- | --- |
| `OptiNetDB.bak` | Backup nativo de SQL Server 2022 de la versión final de la base de datos |
| `scripts/01_ddl.sql` | Creación de la BD, tablas, PK, FK, restricciones e índices |
| `scripts/02_sp_triggers.sql` | Procedimientos almacenados, vistas y triggers de auditoría |
| `scripts/03_seed.sql` | Datos de prueba: 540 estaciones base, usuarios, OT, tickets y repuestos |

> **Pendiente (OPT-27):** el `OptiNetDB.bak` actual se generó en una instancia `MSSQL17` (SQL Server 2025), por lo que no se puede restaurar en SQL Server 2022. Hay que regenerarlo en SQL Server 2022 con los pasos de la sección "Generar el backup", después de integrar el PR #25 (agrega el trigger `trg_Nodo_ValidarBaja`).

## Opción 1: restaurar el backup

```sql
RESTORE DATABASE OptiNetDB
FROM DISK = 'C:\ruta\a\optinet-enterprise\db-backup\OptiNetDB.bak'
WITH REPLACE;
```

## Opción 2: crear la base desde los scripts

Abrir cada archivo en SSMS y ejecutarlo completo (F5), **en este orden**:

1. `01_ddl.sql` (borra y vuelve a crear `OptiNetDB`)
2. `02_sp_triggers.sql`
3. `03_seed.sql`

## Generar el backup (.bak)

Con la base creada desde los scripts, en SSMS sobre una instancia **SQL Server 2022** (un backup hecho en una versión más nueva, como SQL Server 2025, no se puede restaurar en 2022):

```sql
BACKUP DATABASE OptiNetDB
TO DISK = 'C:\Backups\OptiNetDB.bak'
WITH FORMAT, INIT, NAME = 'OptiNetDB - Backup completo';
```

Para comprobar que el archivo corresponde a `OptiNetDB`:

```sql
RESTORE HEADERONLY FROM DISK = 'C:\Backups\OptiNetDB.bak';
```

La columna `DatabaseName` debe decir `OptiNetDB`. Luego copiar el archivo a `db-backup/OptiNetDB.bak`.

## Usuarios de prueba

Todos tienen la contraseña **`OptiNet2026*`** (guardada con hash BCrypt, costo 12).

| Usuario | Rol |
| --- | --- |
| `admin` | Administrador |
| `noc01` | Ingeniero NOC |
| `supervisor01` | Supervisor de Mantenimiento |
| `tecnico01` | Técnico de Campo (Cuadrilla Alfa) |
| `tecnico02` | Técnico de Campo (Cuadrilla Bravo) |
| `almacen01` | Jefe de Almacén |
| `bloqueado01` | Técnico de Campo con la cuenta bloqueada |

Responsables: Michel Portocarrero (scripts SQL) y Segundo Condezo (backup .bak y prueba de restauración).
