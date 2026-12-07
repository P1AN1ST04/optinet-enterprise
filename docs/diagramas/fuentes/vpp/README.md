# Fuentes de los diagramas de `docs/OptiNet.vpp`

| Diagrama en el .vpp | Fuente | Cómo se cargó |
|---|---|---|
| Diagrama de clases de diseño | `gen_clases.py` | `python gen_clases.py clases.xml` y luego Project > Import > XML |
| Secuencia - Iniciar sesión (Login) | `login.txt` | Project > Import > Text Based Sequence Diagram |
| Secuencia - Cerrar Orden de Trabajo | `cierre_ot.txt` | Project > Import > Text Based Sequence Diagram |
| Diagrama ER físico - OptiNetDB | `gen_er.py` + `db-backup/scripts/01_ddl.sql` | `python gen_er.py ../../../../db-backup/scripts/01_ddl.sql er.xml` y luego Project > Import > XML |

Notas:

- Los diagramas de casos de uso (CU Negocio y CU Sistema M1 a M6) se dibujaron a mano en Visual Paradigm.
- En el ER, Visual Paradigm muestra tipos genéricos (`varchar`, `timestamp`, `integer`). El tipo exacto de SQL Server
  (`NVARCHAR(50)`, `DATETIME2(0)`, `INT IDENTITY`, etc.) queda en la propiedad *Type Name* de cada columna.
- Las secuencias siguen a `04_secuencia_login.puml` y `05_secuencia_cierre_ot.puml`, con numeración de un solo nivel.
