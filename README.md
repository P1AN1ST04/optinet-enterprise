# OptiNet Enterprise

Sistema de escritorio para la gestión de infraestructura de telecomunicaciones: estaciones base (nodos), órdenes de trabajo de mantenimiento, inventario de repuestos e incidencias NOC.

**Curso:** Ingeniería de Software (CIB02) — FIEE, Universidad Nacional de Ingeniería — Ciclo 2026-II
**Docente:** Ing. Homar Dávila Padilla

## Equipo

| Rol | Integrante |
| --- | --- |
| Product Owner | Jafet Benjamin Tongombol Huerta |
| Scrum Master | Walter Angel Espinoza Bailon |
| Lead Software Engineer (JavaFX / Backend MVC) y DBA | Michel Portocarrero Rodriguez |
| QA & Testing | Segundo Eugenio Condezo |

## Tecnologías

| Aspecto | Tecnología |
| --- | --- |
| Lenguaje | Java |
| JDK | 21 (21.0.12) |
| Interfaz | JavaFX 21 + FXML + CSS (Gluon Scene Builder) |
| Arquitectura | MVC (paquetes modelo, vista, controlador y datos) + capa de servicio |
| Base de datos | Microsoft SQL Server 2022, mediante JDBC (mssql-jdbc) y PreparedStatement |
| Pool de conexiones | HikariCP |
| Build | Apache Maven |
| IDE | IntelliJ IDEA 2025.3.6.1 |
| Gestión ágil | Scrum en Linear (vinculado a este repositorio) |
| Pruebas | JUnit 5 + Mockito |

## Módulos

| Módulo | Qué hace | Perfiles |
| --- | --- | --- |
| Login y RBAC | Contraseñas con BCrypt (costo 12), bloqueo al 3er intento fallido, log de accesos y menú según el rol | Todos |
| Nodos | CRUD de estaciones base con coordenadas, tecnología, energía y estado; búsqueda y filtros | Admin, NOC (consulta), Supervisor |
| Órdenes de Trabajo | OT preventivas y correctivas con SLA por prioridad, asignación de cuadrilla, avance y cierre por el supervisor | Admin, NOC, Supervisor, Técnico (solo su cuadrilla) |
| Inventario | Stock con alertas de reposición; entradas por guía de remisión y salidas **solo con OT abierta** | Admin, Jefe de Almacén, Supervisor (consulta) |
| Tickets NOC | Incidencias P1–P4 con semáforo SLA, escalamiento y generación de la OT correctiva | Admin, NOC, Supervisor |
| Reportes | MTTR, MTBF y disponibilidad de la red y de cada nodo por periodo, con meta de 99.85 % y exportación a Excel (CSV) | Admin, NOC, Supervisor |
| Auditoría | Log de INSERT/UPDATE/DELETE (triggers), MTTR promedio y desbloqueo de cuentas | Admin |

## Usuarios de prueba

Todos con la contraseña **`OptiNet2026*`**: `admin`, `noc01`, `supervisor01`, `tecnico01`, `tecnico02`, `almacen01` y `bloqueado01` (cuenta bloqueada para probar el desbloqueo). Ver [`db-backup/README.md`](db-backup/README.md).

## Estructura del repositorio

```
optinet-enterprise/
├── src/
│   ├── main/java/edu/uni/optinet/
│   │   ├── MainApp.java   Clase de arranque JavaFX
│   │   ├── Launcher.java  Clase que se ejecuta (Run en IntelliJ y .jar)
│   │   ├── modelo/        Entidades del dominio (Nodo, OrdenTrabajo, Repuesto, Ticket, Usuario...)
│   │   ├── datos/         ConexionBD y DAO con PreparedStatement
│   │   ├── servicio/      Reglas de negocio (BCrypt, SLA, stock, validaciones)
│   │   └── controlador/   Controladores JavaFX (solo eventos de la vista)
│   ├── main/resources/edu/uni/optinet/
│   │   ├── vista/         Vistas FXML (Login.fxml, Principal.fxml...)
│   │   └── css/           Hojas de estilo
│   └── test/java/         Pruebas JUnit 5 + Mockito
├── db-backup/             Backup .bak de SQL Server y scripts SQL
├── docs/                  Documento de sustentación y diagramas Visual Paradigm (.vpp)
└── README.md
```

## Backup de la base de datos

- **Carpeta:** [`db-backup/`](db-backup/)
- **Archivo:** `db-backup/OptiNetDB.bak` (backup nativo de SQL Server 2022)
- **Scripts:** `db-backup/scripts/` (DDL, procedimientos almacenados, triggers y datos de prueba)

Para restaurar desde SSMS o T-SQL:

```sql
RESTORE DATABASE OptiNetDB
FROM DISK = 'C:\ruta\a\optinet-enterprise\db-backup\OptiNetDB.bak'
WITH REPLACE;
```

> Si el archivo `.bak` supera el tamaño permitido por GitHub, el enlace de descarga estará en `db-backup/RUTA.txt`.

## Cómo ejecutar el proyecto

1. Instalar **JDK 21** y **SQL Server 2022**.
2. Restaurar el backup `.bak`, o ejecutar en SSMS los scripts de `db-backup/scripts/` en orden (01, 02 y 03).
3. Copiar `src/main/resources/db.properties.example` como `db.properties` en la misma carpeta y poner el usuario y la contraseña de su SQL Server.
4. Abrir la carpeta del proyecto en IntelliJ IDEA (se detecta como proyecto Maven) y ejecutar la clase `edu.uni.optinet.Launcher`, o desde la terminal:

```bash
mvn javafx:run
```

### Ejecutar las pruebas unitarias

```bash
mvn test
```

### Generar el .jar ejecutable

```bash
mvn clean package
java -jar target/optinet-enterprise-1.0.0-jar-with-dependencies.jar
```

Para ejecutar el `.jar` en otra PC, colocar un archivo `db.properties` en la misma carpeta desde donde se ejecuta.

## Flujo de trabajo (Git + Linear)

- `main`: versión estable de entrega. Nadie sube directo a `main`.
- `develop`: integración del equipo.
- Cada tarea se trabaja en una rama `feature/OPT-XX-descripcion` creada desde `develop`.
- El ID de la tarea de Linear (por ejemplo `OPT-12`) va en el nombre de la rama y en el mensaje del commit, para que quede vinculado en Linear.
- Al terminar, Pull Request hacia `develop` con al menos una aprobación.

```bash
git checkout develop
git pull
git checkout -b feature/OPT-12-crud-nodos
# ... cambios ...
git commit -m "OPT-12 CRUD de nodos: listado y formulario"
git push -u origin feature/OPT-12-crud-nodos
```
