# 8.5 Plan de Pruebas y Casos de Prueba (Sprint 6)

* **Proyecto:** OptiNet Enterprise v1.0
* **Curso:** Ingeniería de Software CIB02 (FIEE-UNI 2026-II)
* **Responsable:** Segundo
* **Estado del Plan:** Diseñado (Pendiente de Ejecución)

---

## Matriz de Casos de Prueba - Formato Oficial

### 1. Pruebas Funcionales

| ID | Descripción | Datos de entrada | Resultado esperado | Resultado obtenido | Estado |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **CP-FUNC-01** | Login correcto en el sistema. | Usuario: `admin`<br>Contraseña: `Admin123*` | El sistema valida con BCrypt, otorga acceso y carga el Menú Principal según el rol. | | *Pendiente* |
| **CP-FUNC-02** | Login fallido por credenciales incorrectas. | Usuario: `admin`<br>Contraseña: `WrongPass` | El sistema deniega el acceso y muestra un mensaje de alerta: "Credenciales incorrectas". | | *Pendiente* |
| **CP-FUNC-03** | Bloqueo automático de cuenta tras 3 intentos fallidos. | Usuario: `tecnico1`<br>Contraseña errónea ingresada 3 veces consecutivas. | El sistema bloquea temporalmente el usuario y muestra alerta de cuenta suspendida. | | *Pendiente* |
| **CP-FUNC-04** | Registro, consulta, edición y eliminación (CRUD) de Nodos. | Nombre: `Nodo_Rimac_01`<br>Tipo: `Macrocelda`<br>Estado: `Activo` | El nodo se guarda, actualiza y elimina correctamente en SQL Server, reflejándose en la interfaz de JavaFX. | | *Pendiente* |
| **CP-FUNC-05** | Creación de una nueva Orden de Trabajo (OT). | ID Nodo: `N-001`<br>Cuadrilla: `C-02`<br>Descripción: `Mantenimiento preventivo` | Se genera la OT con estado inicial "Abierta" y se almacena el registro en la base de datos. | | *Pendiente* |
| **CP-FUNC-06** | Cierre de una Orden de Trabajo (OT) existente. | ID OT: `OT-1024`<br>Informe Técnico: `Cambio de tarjeta de red completado.` | El estado de la OT cambia a "Cerrada" y se registra la fecha y hora exacta del cierre. | | *Pendiente* |

### 2. Pruebas de Transacciones (Base de Datos SQL Server)

| ID | Descripción | Datos de entrada | Resultado esperado | Resultado obtenido | Estado |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **CP-TRAN-01** | Salida de repuesto del inventario asociada a una OT válida. | ID Repuesto: `REP-50`<br>Cantidad: `2`<br>ID OT válido: `OT-1024` | El sistema registra la salida del material y descuenta exitosamente el stock del inventario. | | *Pendiente* |
| **CP-TRAN-02** | Computar rechazo si no se vincula a una OT válida. | ID Repuesto: `REP-50`<br>Cantidad: `2`<br>ID OT: `[Vacío]` o `Inexistente` | El sistema impide la transacción y lanza un error: "Se requiere una OT válida para retirar repuestos". | | *Pendiente* |
| **CP-TRAN-03** | Verificación de Rollback ante error imprevisto. | Registrar salida de repuesto insertando un dato corrupto a propósito en el detalle. | La transacción de SQL Server se cancela por completo; el stock original no se altera. | | *Pendiente* |

### 3. Pruebas de Validaciones (Interfaz JavaFX)

| ID | Descripción | Datos de entrada | Resultado esperado | Resultado obtenido | Estado |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **CP-VAL-01** | Intento de guardar formulario con campos vacíos. | Crear OT con el campo "Descripción" en blanco. | La interfaz JavaFX muestra una alerta indicando: "Todos los campos obligatorios deben ser completados". | | *Pendiente* |
| **CP-VAL-02** | Registro de nodo con coordenadas fuera de rango peruano. | Latitud: `+95.0000`<br>Longitud: `-190.0000` | El sistema valida que los rangos numéricos sean reales y geográficamente coherentes, bloqueando el guardado. | | *Pendiente* |
| **CP-VAL-03** | Intento de retiro de repuestos generando stock negativo. | Cantidad solicitada: `50`<br>Stock actual en almacén: `12` | El sistema deniega la operación con el mensaje: "Stock insuficiente para realizar el despacho". | | *Pendiente* |

### Evidencia de Ejecución de Pruebas (JUnit 5 + Mockito)
![Evidencia Pruebas Unitarias](Evidencia_Pruebas_Unitarias_Seccion_8.5.png)
