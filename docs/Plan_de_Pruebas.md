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

- JDK 21, IntelliJ IDEA 2025.3.6.1, SQL Server 2025.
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
| CP-FUN-01 | Login con campos vacíos | Usuario y contraseña vacíos | Mensaje "Ingrese usuario y contraseña." y no consulta la BD | Se muestra el mensaje esperado. `AuthServiceTest.camposVacios` confirma que no se consulta la BD (Evidencia 3) | ✅ |
| CP-FUN-02 | Login correcto | `admin` / `OptiNet2026*` | Ingresa a la pantalla principal con los 5 módulos del menú | Ingresó correctamente con admin. Se visualiza el menú principal con los 5 módulos (Evidencia 4) | ✅ |
| CP-FUN-03 | Login con contraseña incorrecta | `noc01` / `Clave123` | Mensaje "Usuario o contraseña incorrectos." y registro en `LogAcceso` | El sistema rechazó el ingreso mostrando el mensaje 'Usuario o contraseña incorrectos' (Evidencia 5) | ✅ |
| CP-FUN-04 | Usuario inexistente | `fantasma` / `OptiNet2026*` | Mismo mensaje genérico que CP-FUN-03 | El sistema rechazó el ingreso mostrando el mismo mensaje genérico de credenciales incorrectas. | ✅ |
| CP-FUN-05 | Bloqueo al 3er intento fallido | `tecnico01` con contraseña errónea 3 veces | Al tercer intento: "Cuenta bloqueada por 3 intentos fallidos. Contacte al administrador." | Tras 3 intentos fallidos, el sistema bloqueó la cuenta y mostró el mensaje de contacto al administrador. (Evidencia 6) | ✅ |
| CP-FUN-06 | Cuenta bloqueada con contraseña correcta | `bloqueado01` / `OptiNet2026*` | No ingresa; mensaje de cuenta bloqueada | El sistema denegó el acceso al usuario bloqueado, mostrando el mensaje correspondiente, a pesar de ingresar la contraseña correcta. | ✅ |
| CP-FUN-07 | Desbloqueo por el Administrador | `admin` → Auditoría → seleccionar `bloqueado01` → Desbloquear | "Cuenta bloqueado01 desbloqueada." y luego puede iniciar sesión | El administrador desbloqueó la cuenta correctamente desde el módulo de Auditoría. El sistema mostró el mensaje de confirmación. (Evidencia 7) | ✅ |
| CP-FUN-08 | Menú según el rol | Ingresar con `almacen01` | El menú muestra solo "Inventario" | El menú mostró únicamente el módulo de Inventario, ocultando las opciones no permitidas para el rol de Jefe de Almacén. (Evidencia 8) | ✅ |
| CP-FUN-09 | Registrar nodo | `admin` → Nodos → Código `EB-LIM-900`, Nombre `San Isidro 99`, Región Lima, Torre Autosoportada, LTE/5G NR, Lat `-12.0975`, Lon `-77.0365`, Red Comercial | "Nodo registrado correctamente." y aparece en la tabla | El sistema registró el nodo EB-LIM-900 correctamente y lo mostró en la tabla de nodos. (Evidencia 9) | ✅ |
| CP-FUN-10 | Editar y dar de baja un nodo | Seleccionar `EB-LIM-900` → cambiar nombre → Guardar → Dar de baja | Se guardan los cambios; tras la baja deja de aparecer en la tabla | Se editó el nombre del nodo correctamente y se guardó. Tras dar de baja, el nodo dejó de aparecer en la tabla. (Evidencia 10) | ✅ |
| CP-FUN-11 | El NOC solo consulta nodos | Ingresar con `noc01` → Nodos | Botones Nuevo, Guardar y Dar de baja deshabilitados | Los botones de edición (Nuevo, Guardar, Dar de baja) se encuentran deshabilitados para el rol de Ingeniero NOC. (Evidencia 11) | ✅ |
| CP-FUN-12 | Crear OT correctiva | `noc01` → OT → Nueva OT: nodo `EB-LIM-001`, Correctivo, P1, Cuadrilla Alfa, descripción "Caída de portadora LTE sector 2" | "Orden de trabajo creada."; límite SLA = creación + 4 h; el nodo pasa a "En Mantenimiento" | La OT correctiva se creó correctamente con prioridad P1, mostrando el mensaje de éxito y cambiando el estado del nodo a En Mantenimiento. (Evidencia 12) | ✅ |
| CP-FUN-13 | Avance de la OT por el técnico | `tecnico01` → OT asignada a Cuadrilla Alfa → Iniciar → En espera | El estado cambia a "En Proceso" y luego a "En Espera de Materiales" | El técnico pudo iniciar la OT y luego cambiarla a 'En Espera de Materiales' correctamente. (Evidencia 13) | ✅ |
| CP-FUN-14 | Cierre de OT por el supervisor | `supervisor01` → OT en proceso → diagnóstico "Se reemplazó la RRU del sector 2" → Cerrar OT | "OT cerrada correctamente."; el nodo vuelve a "Activo" si no tiene otras OT abiertas | El supervisor cerró la OT correctamente ingresando el diagnóstico. El sistema cambió el estado de la OT a Cerrada y liberó el nodo. (Evidencia 14) | ✅ |
| CP-FUN-15 | Registrar ticket NOC | `noc01` → Tickets → Nuevo: `EB-LIM-001`, P2, "Pérdida de enlace de microondas" | "Ticket registrado."; vencimiento SLA = apertura + 8 h | El ticket se registró correctamente con prioridad P2. Se verificó que el sistema calculó el SLA de 8 horas. (Evidencia 15) | ✅ |
| CP-FUN-16 | Generar OT desde un ticket | Seleccionar el ticket de CP-FUN-15 → Generar OT correctiva | Se crea una OT correctiva P2 vinculada; el ticket pasa a "En Atención" | Se generó la OT correctiva P2 desde el ticket. El sistema cambió automáticamente el estado del ticket a 'En Atención'. (Evidencia 16) | ✅ |
| CP-FUN-17 | Generar reporte de confiabilidad | `supervisor01`, módulo Reportes, periodo de los últimos 30 días → Generar → Exportar CSV | Muestra MTTR, MTBF y disponibilidad por nodo, marca los nodos bajo 99.85 % y el CSV abre en Excel con los mismos valores | **❌ FALLO parcial:** Con el periodo 06/11/2026 a 06/12/2026 el reporte muestra disponibilidad de red 99.852 %, MTTR 28.41 h y MTBF 15207.55 h, con 26 fallas en 540 nodos y 26 nodos bajo la meta marcados en rojo (Evidencia 27). El CSV se exporta con los mismos valores, pero usa coma decimal: en un Windows con configuración es-PE (punto decimal) Excel lee 82,938 como 82938 y deja MTTR y MTBF como texto (Evidencia 28). Además, un nodo con 0 fallas en el periodo (`EB-LIM-087`) muestra MTTR 35.58 h porque su OT se abrió antes del periodo y se cerró dentro de él. | ❌ |

## 4. Pruebas de transacciones (SQL Server)

| ID | Caso | Datos de entrada | Resultado esperado | Resultado obtenido | Estado |
| --- | --- | --- | --- | --- | --- |
| CP-TRX-01 | Salida de repuesto con OT abierta | `almacen01` → Inventario → `SFP-10G-LR`, Salida, OT `OT-000086`, cantidad 2 | "Movimiento registrado. Stock actual: 40."; aparece en el historial con la OT | Se registró la salida de 2 unidades de SFP-10G-LR vinculada a la OT-000086. El stock se actualizó a 40 y el movimiento quedó en el historial. (Evidencia 17) | ✅ |
| CP-TRX-02 | Salida sin OT | `SFP-10G-LR`, Salida, sin OT, cantidad 1 | "Toda salida de repuesto requiere una orden de trabajo." y el stock no cambia | El sistema bloqueó la operación mostrando el mensaje 'Toda salida de repuesto requiere una orden de trabajo'. El stock no sufrió cambios. (Evidencia 18) | ✅ |
| CP-TRX-03 | Rollback por stock insuficiente en el SP | Ejecutar en SSMS: `EXEC dbo.sp_SalidaRepuesto @IdRepuesto = 4, @Cantidad = 10, @IdOT = 86, @IdUsuario = 6;` | Error 50044 "Stock insuficiente para la salida solicitada."; `StockActual` de `RRU-B28-700` sigue en 3 y no se inserta movimiento | El procedimiento almacenado lanzó el error 50044 'Stock insuficiente'. Se verificó en la BD que el stock del repuesto se mantuvo en 3, confirmando el rollback. (Evidencia 19) | ✅ |
| CP-TRX-04 | Cierre de OT transaccional | Cerrar una OT correctiva desde la app | En una sola transacción: OT "Cerrada", nodo "Activo" y ticket vinculado "Resuelto" | Al cerrar la OT, el sistema actualizó el estado de la OT a Cerrada, resolvió el ticket vinculado y liberó el nodo en una sola transacción. | ✅ |
| CP-TRX-05 | Auditoría automática | Editar un nodo (CP-FUN-10) y luego abrir Auditoría con `admin` | Aparece un registro UPDATE de la tabla Nodo con el usuario `admin` y los valores antes/después en JSON | Al editar el nodo, el sistema registró automáticamente la acción UPDATE en la tabla de Auditoría, asociada al usuario admin con los valores modificados. (Evidencia 20) | ✅ |

## 5. Pruebas de validaciones

| ID | Caso | Datos de entrada | Resultado esperado | Resultado obtenido | Estado |
| --- | --- | --- | --- | --- | --- |
| CP-VAL-01 | Formato del código de nodo | Código `LIMA-1` | "El código debe tener el formato EB-XXX-000 (ej. EB-LIM-001)." | El sistema rechazó el código 'LIMA-1' mostrando el mensaje de formato correcto en la interfaz. (Evidencia 21) | ✅ |
| CP-VAL-02 | Coordenadas fuera del Perú | Latitud `40.4168` | "Las coordenadas están fuera del territorio peruano." | El sistema rechazó la latitud 40.4168 mostrando el mensaje de coordenadas fuera del territorio peruano en la interfaz. (Evidencia 22) | ✅ |
| CP-VAL-03 | Código de nodo duplicado | Código `EB-LIM-001` (ya existe) | "Ya existe un nodo con el código EB-LIM-001." | El sistema rechazó el registro mostrando el mensaje 'Ya existe un nodo con el código EB-LIM-001'. | ✅ |
| CP-VAL-04 | No dar de baja un nodo con OT abiertas | Nodo con 2 OT abiertas | "No se puede dar de baja: el nodo tiene 2 orden(es) de trabajo abierta(s)." | **❌ FALLO:** El sistema permitió dar de baja el nodo, a pesar de tener una OT abierta (contradice la regla de negocio). (Evidencia 23) | ❌ |
| CP-VAL-05 | Descripción de OT muy corta | Descripción "corta" | "La descripción debe tener al menos 10 caracteres." | El sistema rechazó la descripción 'corta' mostrando el mensaje de mínimo 10 caracteres en la interfaz. | ✅ |
| CP-VAL-06 | Cierre de OT sin diagnóstico | Diagnóstico vacío | "El diagnóstico debe tener al menos 10 caracteres." | El sistema impidió el cierre de la OT mostrando el mensaje de mínimo 10 caracteres en el diagnóstico. | ✅ |
| CP-VAL-07 | El técnico no mueve OT de otra cuadrilla | `tecnico01` sobre una OT de la Cuadrilla Bravo | "Esta OT no pertenece a su cuadrilla." | El sistema impidió que el técnico avanzara una OT de la Cuadrilla Bravo, mostrando el mensaje de restricción. (Evidencia 24) | ✅ |
| CP-VAL-08 | Salida mayor que el stock | `RRU-B28-700` (stock 3), cantidad 5 | "Stock insuficiente: hay 3 und de RRU-B28-700." | El sistema impidió la salida mostrando el mensaje de stock insuficiente, indicando que solo hay 3 unidades. | ✅ |
| CP-VAL-09 | Cantidad no válida | Cantidades `0`, `-2`, `dos`, `1.5` | "La cantidad debe ser un número entero." o "La cantidad debe estar entre 1 y 1000." | El sistema rechazó todas las cantidades inválidas (0, -2, letras, decimales) mostrando los mensajes de validación correspondientes. | ✅ |
| CP-VAL-10 | Entrada sin guía de remisión | Entrada de 10 unidades sin guía | "Ingrese el número de la guía de remisión." | El sistema impidió el registro de la entrada al no ingresar la guía de remisión, mostrando el mensaje de validación. (Evidencia 25) | ✅ |
| CP-VAL-11 | Cerrar ticket sin resolverlo | Ticket "Abierto" → Cerrar | El botón "Cerrar" permanece deshabilitado mientras el ticket no esté "Resuelto"; si la operación se invoca igual, el servicio responde "No se puede pasar de "Abierto" a "Cerrado"." | La interfaz deshabilita el botón 'Cerrar' mientras el ticket está en estado 'Abierto', impidiendo la transición inválida antes de ser resuelto. | ✅ |
| CP-VAL-12 | Sin conexión a la base de datos | `admin` / `OptiNet2026*` con SQL Server detenido o `db.properties` incorrecto | Mensaje genérico "No se pudo conectar a la base de datos." y el detalle técnico solo en consola | Se muestra el mensaje esperado (Evidencia 26) | ✅ |

## 6. Resumen

| Tipo | Casos | ✅ Ejecutados | ❌ Fallos (Bugs) | ⏳ Pendientes con BD |
| --- | --- | --- | --- | --- |
| Funcionales | 17 | 16 | 1 | 0 |
| Transacciones | 5 | 5 | 0 | 0 |
| Validaciones | 12 | 11 | 1 | 0 |
| **Total** | **34** | **32** | **2** | **0** |

Pruebas unitarias: **62 pruebas, 0 fallos, 0 errores** en la ejecución registrada (`mvn test`, Evidencia 2). Tras integrar OPT-32 y OPT-33, la suite tiene **76 pruebas, 0 fallos** y 86 % de cobertura de líneas en la capa de servicio (JaCoCo, `mvn verify`).

> **Nota:** El caso CP-VAL-04 falló (❌) detectando un bug crítico en la baja de nodos con OTs abiertas. Se reportó en la tarea `OPT-32` de Linear. La corrección está en el PR #25 (baja atómica en el DAO y trigger `trg_Nodo_ValidarBaja`); cuando se integre a `develop` hay que volver a ejecutar CP-VAL-04 y actualizar su resultado y la Evidencia 23.

## 7. Evidencias

Cada evidencia se cita en la columna "Resultado obtenido" del caso que respalda. Los casos sin evidencia propia se verificaron con la prueba unitaria indicada.

**Evidencia 1.** Pantalla de inicio de sesión (JavaFX 21)

![Pantalla de inicio de sesión (JavaFX 21)](evidencia-login-vista-principal.png)

**Evidencia 2.** Ejecución de las 62 pruebas unitarias (JUnit 5 + Mockito): BUILD SUCCESS

![Ejecución de las 62 pruebas unitarias (JUnit 5 + Mockito): BUILD SUCCESS](Evidencia_Pruebas_Unitarias_Seccion_8.5.png)

**Evidencia 3.** CP-FUN-01: Login con campos vacíos

![CP-FUN-01: Login con campos vacíos](evidencia-login-campos-vacios.png)

**Evidencia 4.** CP-FUN-02: Login exitoso y menú principal

![CP-FUN-02: Login exitoso y menú principal](evidencia_CP-FUN-02_login_exitoso.png)

**Evidencia 5.** CP-FUN-03: Mensaje de contraseña incorrecta

![CP-FUN-03: Mensaje de contraseña incorrecta](evidencia_CP-FUN-03_clave_incorrecta.png)

**Evidencia 6.** CP-FUN-05: Bloqueo de cuenta tras 3 intentos

![CP-FUN-05: Bloqueo de cuenta tras 3 intentos](evidencia_CP-FUN-05_bloqueo_3_intentos.png)

**Evidencia 7.** CP-FUN-07: Desbloqueo de cuenta por el Administrador

![CP-FUN-07: Desbloqueo de cuenta por el Administrador](evidencia_CP-FUN-07_desbloqueo_admin.png)

**Evidencia 8.** CP-FUN-08: Menú restringido para el rol de Almacén

![CP-FUN-08: Menú restringido para el rol de Almacén](evidencia_CP-FUN-08_menu_por_rol_almacen.png)

**Evidencia 9.** CP-FUN-09: Registro exitoso de un nodo

![CP-FUN-09: Registro exitoso de un nodo](evidencia_CP-FUN-09_registrar_nodo.png)

**Evidencia 10.** CP-FUN-10: Nodo dado de baja

![CP-FUN-10: Nodo dado de baja](evidencia_CP-FUN-10_baja_nodo.png)

**Evidencia 11.** CP-FUN-11: Botones deshabilitados para el rol NOC

![CP-FUN-11: Botones deshabilitados para el rol NOC](evidencia_CP-FUN-11_noc_solo_consulta.png)

**Evidencia 12.** CP-FUN-12: Creación de una OT correctiva

![CP-FUN-12: Creación de una OT correctiva](evidencia_CP-FUN-12_crear_ot.png)

**Evidencia 13.** CP-FUN-13: Técnico avanza la OT

![CP-FUN-13: Técnico avanza la OT](evidencia_CP-FUN-13_tecnico_avanza_ot.png)

**Evidencia 14.** CP-FUN-14: Cierre de OT

![CP-FUN-14: Cierre de OT](evidencia_CP-FUN-14_cerrar_ot.png)

**Evidencia 15.** CP-FUN-15: Registro de ticket NOC

![CP-FUN-15: Registro de ticket NOC](evidencia_CP-FUN-15_registrar_ticket.png)

**Evidencia 16.** CP-FUN-16: Generación de OT desde ticket

![CP-FUN-16: Generación de OT desde ticket](evidencia_CP-FUN-16_generar_ot_ticket.png)

**Evidencia 17.** CP-TRX-01: Salida de repuesto con OT

![CP-TRX-01: Salida de repuesto con OT](evidencia_CP-TRX-01_salida_repuesto_ot.png)

**Evidencia 18.** CP-TRX-02: Salida bloqueada sin OT

![CP-TRX-02: Salida bloqueada sin OT](evidencia_CP-TRX-02_salida_sin_ot.png)

**Evidencia 19.** CP-TRX-03: Rollback por stock insuficiente en SQL Server

![CP-TRX-03: Rollback por stock insuficiente en SQL Server](evidencia_CP-TRX-03_rollback_stock.png)

**Evidencia 20.** CP-TRX-05: Auditoría automática de modificación

![CP-TRX-05: Auditoría automática de modificación](evidencia_CP-TRX-05_auditoria_nodo.png)

**Evidencia 21.** CP-VAL-01: Validación del formato de código de nodo

![CP-VAL-01: Validación del formato de código de nodo](evidencia_CP-VAL-01_formato_codigo.png)

**Evidencia 22.** CP-VAL-02: Validación de coordenadas fuera del Perú

![CP-VAL-02: Validación de coordenadas fuera del Perú](evidencia_CP-VAL-02_coordenadas_fuera_peru.png)

**Evidencia 23.** CP-VAL-04: Defecto, el sistema permitió dar de baja un nodo con OT abierta

![CP-VAL-04: Defecto, el sistema permitió dar de baja un nodo con OT abierta](evidencia_CP-VAL-04_bug_baja_nodo_permitida.png)

**Evidencia 24.** CP-VAL-07: Filtro de OT por cuadrilla para el técnico

![CP-VAL-07: Filtro de OT por cuadrilla para el técnico](evidencia_CP-VAL-07_tecnico_filtro_cuadrilla.png)

**Evidencia 25.** CP-VAL-10: Validación de entrada sin guía de remisión

![CP-VAL-10: Validación de entrada sin guía de remisión](evidencia_CP-VAL-10_entrada_sin_guia.png)

**Evidencia 26.** CP-VAL-12: Mensaje genérico sin conexión a la base de datos

![CP-VAL-12: Mensaje genérico sin conexión a la base de datos](evidencia-login-control-excepcion-bd.png)

**Evidencia 27.** CP-FUN-17: Reporte de MTTR, MTBF y disponibilidad por nodo (06/11/2026 a 06/12/2026)

![CP-FUN-17: Reporte de MTTR, MTBF y disponibilidad por nodo](evidencia_CP-FUN-17_reporte_confiabilidad.png)

**Evidencia 28.** CP-FUN-17: CSV exportado abierto en Excel (configuración regional es-PE)

![CP-FUN-17: CSV exportado abierto en Excel](evidencia_CP-FUN-17_csv_excel.png)
