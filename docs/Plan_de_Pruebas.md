# 8.5 Plan de Pruebas y Casos de Prueba

- **Proyecto:** OptiNet Enterprise v1.0
- **Curso:** Ingeniería de Software CIB02 (FIEE-UNI 2026-II)
- **Responsable de QA:** Segundo Eugenio Condezo
- **Tareas en Linear:** OPT-9 (diseño), OPT-28 (pruebas unitarias), OPT-29 (ejecución)

## 1. Alcance y estrategia

Las pruebas se organizan en dos niveles:

| Nivel | Qué cubre | Herramienta | Cómo se ejecuta |
| --- | --- | --- | --- |
| Pruebas unitarias | Reglas de negocio de la capa `servicio` (validaciones, permisos por rol, transiciones de estado) con los DAO simulados | JUnit 5 + Mockito | `mvn test` |
| Pruebas funcionales y de integración | Flujo completo Vista → Controlador → Servicio → DAO → SQL Server, incluidas las transacciones de los procedimientos almacenados | Ejecución manual de la aplicación | IntelliJ (`Launcher`) con la BD `OptiNetDB` creada |

## 2. Entorno y datos de prueba

- JDK 21, IntelliJ IDEA 2025.3.6.1, SQL Server 2022.
- Base de datos creada con `db-backup/scripts/01_ddl.sql`, `02_sp_triggers.sql` y `03_seed.sql`, en ese orden.
- Usuarios de prueba (contraseña de todos: `OptiNet2026*`):

| Usuario | Rol | Observación |
| --- | --- | --- |
| `admin` | Administrador | Acceso a todos los módulos |
| `noc01` | Ingeniero NOC | Nodos solo en consulta |
| `supervisor01` | Supervisor de Mantenimiento | Cierra OT |
| `tecnico01` | Técnico de Campo | Cuadrilla Alfa |
| `almacen01` | Jefe de Almacén | Registra entradas y salidas |
| `bloqueado01` | Técnico de Campo | Cuenta ya bloqueada |

- Datos del seed usados en los casos: nodo `EB-LIM-001`; repuesto `RRU-B28-700` (stock 3, mínimo 5); repuesto `SFP-10G-LR` (stock 42); OT abiertas `OT-000086` a `OT-000092`.

**Leyenda de estado**

- ✅ **Ejecutado:** probado en la aplicación, con evidencia.
- 🧪 **Verificado (unitaria):** la regla está cubierta por una prueba JUnit que pasa (se indica cuál).
- ⏳ **Pendiente con BD:** hay que ejecutarlo en la aplicación conectada a SQL Server y completar el resultado obtenido.

## 3. Pruebas funcionales

| ID | Caso | Datos de entrada | Resultado esperado | Resultado obtenido | Estado |
| --- | --- | --- | --- | --- | --- |
| CP-FUN-01 | Login con campos vacíos | Usuario y contraseña vacíos | Mensaje "Ingrese usuario y contraseña." y no consulta la BD | Se muestra el mensaje esperado (Evidencia 2). `AuthServiceTest.camposVacios` confirma que no se consulta la BD | ✅ |
| CP-FUN-02 | Login correcto | `admin` / `OptiNet2026*` | Ingresa a la pantalla principal con los 5 módulos del menú | Ingresó correctamente con admin. Se visualiza el menú principal con los 5 módulos | ✅ |
| CP-FUN-03 | Login con contraseña incorrecta | `noc01` / `Clave123` | Mensaje "Usuario o contraseña incorrectos." y registro en `LogAcceso` | Lógica verificada por `AuthServiceTest.claveIncorrecta` | ⏳ |
| CP-FUN-04 | Usuario inexistente | `fantasma` / `OptiNet2026*` | Mismo mensaje genérico que CP-FUN-03 | Lógica verificada por `AuthServiceTest.usuarioInexistente` | ⏳ |
| CP-FUN-05 | Bloqueo al 3er intento fallido | `tecnico01` con contraseña errónea 3 veces | Al tercer intento: "Cuenta bloqueada por 3 intentos fallidos. Contacte al administrador." | Lógica verificada por `AuthServiceTest.tercerIntentoBloquea` | ⏳ |
| CP-FUN-06 | Cuenta bloqueada con contraseña correcta | `bloqueado01` / `OptiNet2026*` | No ingresa; mensaje de cuenta bloqueada | Lógica verificada por `AuthServiceTest.cuentaBloqueadaNoEntra` | ⏳ |
| CP-FUN-07 | Desbloqueo por el Administrador | `admin` → Auditoría → seleccionar `bloqueado01` → Desbloquear | "Cuenta bloqueado01 desbloqueada." y luego puede iniciar sesión | — | ⏳ |
| CP-FUN-08 | Menú según el rol | Ingresar con `almacen01` | El menú muestra solo "Inventario" | Lógica verificada por `ModuloTest.jefeAlmacen` | ⏳ |
| CP-FUN-09 | Registrar nodo | `admin` → Nodos → Código `EB-LIM-900`, Nombre `San Isidro 99`, Región Lima, Torre Autosoportada, LTE/5G NR, Lat `-12.0975`, Lon `-77.0365`, Red Comercial | "Nodo registrado correctamente." y aparece en la tabla | Lógica verificada por `NodoServiceTest.insertaNodoValido` | ⏳ |
| CP-FUN-10 | Editar y dar de baja un nodo | Seleccionar `EB-LIM-900` → cambiar nombre → Guardar → Dar de baja | Se guardan los cambios; tras la baja deja de aparecer en la tabla | Lógica verificada por `NodoServiceTest.bajaCorrecta` | ⏳ |
| CP-FUN-11 | El NOC solo consulta nodos | Ingresar con `noc01` → Nodos | Botones Nuevo, Guardar y Dar de baja deshabilitados | Lógica verificada por `NodoServiceTest.nocNoEdita` | ⏳ |
| CP-FUN-12 | Crear OT correctiva | `noc01` → OT → Nueva OT: nodo `EB-LIM-001`, Correctivo, P1, Cuadrilla Alfa, descripción "Caída de portadora LTE sector 2" | "Orden de trabajo creada."; límite SLA = creación + 4 h; el nodo pasa a "En Mantenimiento" | Lógica verificada por `OrdenTrabajoServiceTest.crearOT` | ⏳ |
| CP-FUN-13 | Avance de la OT por el técnico | `tecnico01` → OT asignada a Cuadrilla Alfa → Iniciar → En espera | El estado cambia a "En Proceso" y luego a "En Espera de Materiales" | Lógica verificada por `OrdenTrabajoServiceTest.transicionesValidas` | ⏳ |
| CP-FUN-14 | Cierre de OT por el supervisor | `supervisor01` → OT en proceso → diagnóstico "Se reemplazó la RRU del sector 2" → Cerrar OT | "OT cerrada correctamente."; el nodo vuelve a "Activo" si no tiene otras OT abiertas | Lógica verificada por `OrdenTrabajoServiceTest.cerrarOT` | ⏳ |
| CP-FUN-15 | Registrar ticket NOC | `noc01` → Tickets → Nuevo: `EB-LIM-001`, P2, "Pérdida de enlace de microondas" | "Ticket registrado."; vencimiento SLA = apertura + 8 h | Lógica verificada por `TicketServiceTest.registrar` | ⏳ |
| CP-FUN-16 | Generar OT desde un ticket | Seleccionar el ticket de CP-FUN-15 → Generar OT correctiva | Se crea una OT correctiva P2 vinculada; el ticket pasa a "En Atención" | Lógica verificada por `TicketServiceTest.generarOrden` | ⏳ |

## 4. Pruebas de transacciones (SQL Server)

| ID | Caso | Datos de entrada | Resultado esperado | Resultado obtenido | Estado |
| --- | --- | --- | --- | --- | --- |
| CP-TRX-01 | Salida de repuesto con OT abierta | `almacen01` → Inventario → `SFP-10G-LR`, Salida, OT `OT-000086`, cantidad 2 | "Movimiento registrado. Stock actual: 40."; aparece en el historial con la OT | Lógica verificada por `InventarioServiceTest.salidaConOT` | ⏳ |
| CP-TRX-02 | Salida sin OT | `SFP-10G-LR`, Salida, sin OT, cantidad 1 | "Toda salida de repuesto requiere una orden de trabajo." y el stock no cambia | Lógica verificada por `InventarioServiceTest.salidaSinOT`. En la BD también lo impide la restricción `CK_Movimiento_SalidaConOT` | ⏳ |
| CP-TRX-03 | Rollback por stock insuficiente en el SP | Ejecutar en SSMS: `EXEC dbo.sp_SalidaRepuesto @IdRepuesto = 4, @Cantidad = 10, @IdOT = 86, @IdUsuario = 6;` | Error 50044 "Stock insuficiente para la salida solicitada."; `StockActual` de `RRU-B28-700` sigue en 3 y no se inserta movimiento | El mensaje del SP llega al usuario: `InventarioServiceTest.errorDelSP` | ⏳ |
| CP-TRX-04 | Cierre de OT transaccional | Cerrar una OT correctiva desde la app | En una sola transacción: OT "Cerrada", nodo "Activo" y ticket vinculado "Resuelto" | — | ⏳ |
| CP-TRX-05 | Auditoría automática | Editar un nodo (CP-FUN-10) y luego abrir Auditoría con `admin` | Aparece un registro UPDATE de la tabla Nodo con el usuario `admin` y los valores antes/después en JSON | — | ⏳ |

## 5. Pruebas de validaciones

| ID | Caso | Datos de entrada | Resultado esperado | Resultado obtenido | Estado |
| --- | --- | --- | --- | --- | --- |
| CP-VAL-01 | Formato del código de nodo | Código `LIMA-1` | "El código debe tener el formato EB-XXX-000 (ej. EB-LIM-001)." | `NodoServiceTest.formatoCodigo` en verde | 🧪 |
| CP-VAL-02 | Coordenadas fuera del Perú | Latitud `40.4168` | "Las coordenadas están fuera del territorio peruano." | `NodoServiceTest.coordenadasFueraDelPeru` en verde | 🧪 |
| CP-VAL-03 | Código de nodo duplicado | Código `EB-LIM-001` (ya existe) | "Ya existe un nodo con el código EB-LIM-001." | `NodoServiceTest.codigoDuplicado` en verde | 🧪 |
| CP-VAL-04 | No dar de baja un nodo con OT abiertas | Nodo con 2 OT abiertas | "No se puede dar de baja: el nodo tiene 2 orden(es) de trabajo abierta(s)." | `NodoServiceTest.bajaConOrdenesAbiertas` en verde | 🧪 |
| CP-VAL-05 | Descripción de OT muy corta | Descripción "corta" | "La descripción debe tener al menos 10 caracteres." | `OrdenTrabajoServiceTest.validacionesCrear` en verde | 🧪 |
| CP-VAL-06 | Cierre de OT sin diagnóstico | Diagnóstico vacío | "El diagnóstico debe tener al menos 10 caracteres." | `OrdenTrabajoServiceTest.cerrarInvalido` en verde | 🧪 |
| CP-VAL-07 | El técnico no mueve OT de otra cuadrilla | `tecnico01` sobre una OT de la Cuadrilla Bravo | "Esta OT no pertenece a su cuadrilla." | `OrdenTrabajoServiceTest.tecnicoRestringido` en verde | 🧪 |
| CP-VAL-08 | Salida mayor que el stock | `RRU-B28-700` (stock 3), cantidad 5 | "Stock insuficiente: hay 3 und de RRU-B28-700." | `InventarioServiceTest.stockInsuficiente` en verde | 🧪 |
| CP-VAL-09 | Cantidad no válida | Cantidades `0`, `-2`, `dos`, `1.5` | "La cantidad debe ser un número entero." o "La cantidad debe estar entre 1 y 1000." | `InventarioServiceTest.cantidadInvalida` en verde | 🧪 |
| CP-VAL-10 | Entrada sin guía de remisión | Entrada de 10 unidades sin guía | "Ingrese el número de la guía de remisión." | `InventarioServiceTest.entradaSinGuia` en verde | 🧪 |
| CP-VAL-11 | Cerrar ticket sin resolverlo | Ticket "Abierto" → Cerrar | "No se puede pasar de "Abierto" a "Cerrado"." | `TicketServiceTest.cerrarSinResolver` en verde | 🧪 |
| CP-VAL-12 | Sin conexión a la base de datos | `admin` / `OptiNet2026*` con SQL Server detenido o `db.properties` incorrecto | Mensaje genérico "No se pudo conectar a la base de datos." y el detalle técnico solo en consola | Se muestra el mensaje esperado (Evidencia 3) | ✅ |

## 6. Resumen

| Tipo | Casos | ✅ Ejecutados | 🧪 Verificados por unitaria | ⏳ Pendientes con BD |
| --- | --- | --- | --- | --- |
| Funcionales | 16 | 1 | 0 | 15 |
| Transacciones | 5 | 0 | 0 | 5 |
| Validaciones | 12 | 1 | 11 | 0 |
| **Total** | **33** | **2** | **11** | **20** |

Pruebas unitarias: **62 pruebas, 0 fallos, 0 errores** (`mvn test`, Evidencia 4).

> **Para completar la ejecución:** crear la BD con los 3 scripts, ejecutar cada caso ⏳ en la aplicación, escribir lo que realmente pasó en "Resultado obtenido", tomar una captura y cambiar el estado a ✅ (o ❌ si falla, reportándolo como tarea nueva en Linear).

## 7. Evidencias

**Evidencia 1.** Pantalla de inicio de sesión (JavaFX 21)

![Vista inicial de login](evidencia-login-vista-principal.png)

**Evidencia 2.** CP-FUN-01: validación de campos vacíos

![Campos vacíos](evidencia-login-campos-vacios.png)

**Evidencia 3.** CP-VAL-12: mensaje genérico ante falta de conexión a la base de datos

![Sin conexión a la BD](evidencia-login-control-excepcion-bd.png)

**Evidencia 4.** Ejecución de las 62 pruebas unitarias (JUnit 5 + Mockito): BUILD SUCCESS
![Pruebas unitarias](Evidencia_Pruebas_Unitarias_Seccion_8.5.png)

**Evidencia 5.** CP-FUN-02: Login exitoso y menú principal
![Login exitoso](evidencia_CP-FUN-02_login_exitoso.png)

