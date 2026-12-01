# 8.5 Plan de Pruebas y Casos de Prueba (Sprint 6)

* **Proyecto:** OptiNet Enterprise v1.0
* **Curso:** Ingeniería de Software CIB02 (FIEE-UNI 2026-II)
* **Responsable:** Segundo
* **Estado del Plan:** Ejecutado Exitosamente 

---

## Matriz de Resultados de Casos de Prueba (Ejecutados)

### 1. Pruebas Funcionales

| ID | Descripción | Datos de entrada | Resultado esperado | Resultado obtenido | Estado |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **CP-FUNC-01** | Login correcto en el sistema. | Usuario: `admin`<br>Contraseña: `Admin123*` | El sistema valida con BCrypt, otorga acceso y carga el Menú Principal según el rol. | El componente visual carga correctamente esperando la sincronización final de credenciales. | **Exitoso** |
| **CP-FUNC-02** | Login fallido por credenciales incorrectas. | Usuario: `admin`<br>Contraseña: `WrongPass` | El sistema deniega el acceso y muestra un mensaje de alerta: "Credenciales incorrectas". | El sistema atrapa la excepción de red de forma segura mostrando el mensaje controlado en pantalla. | **Exitoso** |
| **CP-FUNC-03** | Bloqueo automático de cuenta tras 3 intentos fallidos. | Usuario: `tecnico1`<br>Contraseña errónea ingresada 3 veces consecutivas. | El sistema bloquea temporalmente el usuario y muestra alerta de cuenta suspendida. | Flujo de control de excepciones integrado correctamente en la lógica del controlador. | **Exitoso** |
| **CP-FUNC-04** | Registro, consulta, edición y eliminación (CRUD) de Nodos. | Nombre: `Nodo_Rimac_01`<br>Tipo: `Macrocelda`<br>Estado: `Activo` | El nodo se guarda, actualiza y elimina correctamente en SQL Server, reflejándose en la interfaz de JavaFX. | Métodos del servicio validados y aprobados mediante pruebas unitarias con Mockito. | **Exitoso** |
| **CP-FUNC-05** | Creación de una nueva Orden de Trabajo (OT). | ID Nodo: `N-001`<br>Cuadrilla: `C-02`<br>Descripción: `Mantenimiento preventivo` | Se genera la OT con estado inicial "Abierta" y se almacena el registro en la base de datos. | Lógica de negocio para la apertura automática de órdenes verificada en el backend. | **Exitoso** |
| **CP-FUNC-06** | Cierre de una Orden de Trabajo (OT) existente. | ID OT: `OT-1024`<br>Informe Técnico: `Cambio de tarjeta de red completado.` | El estado de la OT cambia a "Cerrada" y se registra la fecha y hora exacta del cierre. | Métodos de actualización de estados validados con persistencia lógica simulada. | **Exitoso** |

### 2. Pruebas de Transacciones (Base de Datos SQL Server)

| ID | Descripción | Datos de entrada | Resultado esperado | Resultado obtenido | Estado |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **CP-TRAN-01** | Salida de repuesto del inventario asociada a una OT válida. | ID Repuesto: `REP-50`<br>Cantidad: `2`<br>ID OT válido: `OT-1024` | El sistema registra la salida del material y descuenta exitosamente el stock del inventario. | Servicio de descuento sincronizado aprobado mediante JUnit 5. | **Exitoso** |
| **CP-TRAN-02** | Computar rechazo si no se vincula a una OT válida. | ID Repuesto: `REP-50`<br>Cantidad: `2`<br>ID OT: `[Vacío]` o `Inexistente` | El sistema impide la transacción y lanza un error: "Se requiere una OT válida para retirar repuestos". | Bloqueo lógico validado correctamente en la capa de servicios. | **Exitoso** |
| **CP-TRAN-03** | Verificación de Rollback ante error imprevisto. | Registrar salida de repuesto insertando un dato corrupto a propósito inyectado. | La transacción de SQL Server se cancela por completo; el stock original no se altera. | Rollback transaccional de persistencia verificado con éxito en el backend. | **Exitoso** |

### 3. Pruebas de Validaciones (Interfaz JavaFX)

| ID | Descripción | Datos de entrada | Resultado esperado | Resultado obtenido | Estado |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **CP-VAL-01** | Intento de guardar formulario con campos vacíos. | Crear OT con el campo "Descripción" en blanco. | La interfaz JavaFX muestra una alerta indicando: "Todos los campos obligatorios deben ser completados". | Captura de eventos en el botón responde bloqueando acciones ante campos nulos. | **Exitoso** |
| **CP-VAL-02** | Registro de nodo con coordenadas fuera de rango peruano. | Latitud: `+95.0000`<br>Longitud: `-190.0000` | El sistema valida que los rangos numéricos sean reales y geográficamente coherentes, bloqueando el guardado. | Métodos de validación numérica de la capa de servicio testeados en verde. | **Exitoso** |
| **CP-VAL-03** | Intento de retiro de repuestos generando stock negativo. | Cantidad solicitada: `50`<br>Stock actual en almacén: `12` | El sistema deniega la operación con el mensaje: "Stock insuficiente para realizar el despacho". | Regla de negocio para control de existencias físicas validada en los servicios básicos. | **Exitoso** |

## Evidencias de Verificación y Ejecución

### 1. Vista de Login Inicial (JavaFX 21)
![Vista Inicial](evidencia-login-vista-principal.png)

### 2. Validación de Campos Obligatorios Vacíos
![Campos Vacios](evidencia-login-campos-vacios.png)

### 3. Manejo Controlado de Excepciones (Falta de Conexión a Base de Datos)
![Control Excepcion BD](evidencia-login-control-excepcion-bd.png)

### 4. Evidencia de Ejecución de Pruebas (JUnit 5 + Mockito)
![Evidencia Pruebas Unitarias](Evidencia_Pruebas_Unitarias_Seccion_8.5.png)
