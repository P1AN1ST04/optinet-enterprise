/* =====================================================================
   OptiNet Enterprise - Procedimientos almacenados, vistas y triggers
   Motor: Microsoft SQL Server 2025
   Tarea Linear: OPT-14
   Requiere: 01_ddl.sql ejecutado antes.
   ===================================================================== */

USE OptiNetDB;
GO

/* =====================================================================
   1. SEGURIDAD
   ===================================================================== */

/* Registra el resultado de un intento de login.
   La contraseña se verifica en Java con BCrypt (AuthService); este SP solo
   actualiza el contador de intentos, bloquea la cuenta al 3er fallo y deja
   el registro en LogAcceso. Devuelve el estado final de la cuenta. */
CREATE OR ALTER PROCEDURE dbo.sp_RegistrarIntentoLogin
    @NombreUsuario  NVARCHAR(50),
    @Exitoso        BIT,
    @EquipoCliente  NVARCHAR(100) = NULL
AS
BEGIN
    SET NOCOUNT ON;
    DECLARE @IdUsuario INT, @Intentos TINYINT, @Bloqueado BIT, @Detalle NVARCHAR(200);

    SELECT @IdUsuario = IdUsuario, @Intentos = IntentosFallidos, @Bloqueado = Bloqueado
    FROM dbo.Usuario
    WHERE NombreUsuario = @NombreUsuario;

    IF @IdUsuario IS NULL
        SET @Detalle = N'Usuario inexistente';
    ELSE IF @Bloqueado = 1
    BEGIN
        SET @Exitoso = 0;
        SET @Detalle = N'Cuenta bloqueada';
    END
    ELSE IF @Exitoso = 1
    BEGIN
        UPDATE dbo.Usuario
        SET IntentosFallidos = 0, UltimoAcceso = SYSDATETIME()
        WHERE IdUsuario = @IdUsuario;
        SELECT @Intentos = 0, @Detalle = N'Acceso correcto';
    END
    ELSE
    BEGIN
        SET @Intentos = @Intentos + 1;
        SET @Bloqueado = CASE WHEN @Intentos >= 3 THEN 1 ELSE 0 END;
        UPDATE dbo.Usuario
        SET IntentosFallidos = @Intentos, Bloqueado = @Bloqueado
        WHERE IdUsuario = @IdUsuario;
        SET @Detalle = CASE WHEN @Bloqueado = 1 THEN N'Contraseña incorrecta - cuenta bloqueada'
                            ELSE N'Contraseña incorrecta' END;
    END

    INSERT INTO dbo.LogAcceso (IdUsuario, NombreUsuario, Exitoso, Detalle, EquipoCliente)
    VALUES (@IdUsuario, @NombreUsuario, @Exitoso, @Detalle, @EquipoCliente);

    SELECT ISNULL(@Intentos, 0) AS IntentosFallidos, ISNULL(@Bloqueado, 0) AS Bloqueado;
END
GO

/* Desbloquea una cuenta (solo lo usa el Administrador). */
CREATE OR ALTER PROCEDURE dbo.sp_DesbloquearUsuario
    @IdUsuario INT
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE dbo.Usuario SET Bloqueado = 0, IntentosFallidos = 0 WHERE IdUsuario = @IdUsuario;
    IF @@ROWCOUNT = 0
        THROW 50001, N'El usuario no existe.', 1;
END
GO

/* =====================================================================
   2. TICKETS NOC
   ===================================================================== */

/* Registra un ticket y calcula su vencimiento según el SLA de la severidad. */
CREATE OR ALTER PROCEDURE dbo.sp_RegistrarTicket
    @IdNodo             INT,
    @Titulo             NVARCHAR(150),
    @Descripcion        NVARCHAR(1000) = NULL,
    @Severidad          CHAR(2),
    @IdUsuarioRegistra  INT
AS
BEGIN
    SET NOCOUNT ON;
    DECLARE @Horas INT, @Ahora DATETIME2(0) = SYSDATETIME();

    SELECT @Horas = HorasAtencion FROM dbo.ParametroSLA WHERE Severidad = @Severidad;
    IF @Horas IS NULL
        THROW 50010, N'Severidad no válida.', 1;
    IF NOT EXISTS (SELECT 1 FROM dbo.Nodo WHERE IdNodo = @IdNodo AND Activo = 1)
        THROW 50011, N'El nodo no existe o está dado de baja.', 1;

    INSERT INTO dbo.Ticket (IdNodo, Titulo, Descripcion, Severidad, FechaApertura, FechaVencimientoSLA, IdUsuarioRegistra)
    VALUES (@IdNodo, @Titulo, @Descripcion, @Severidad, @Ahora, DATEADD(HOUR, @Horas, @Ahora), @IdUsuarioRegistra);

    SELECT CAST(SCOPE_IDENTITY() AS INT) AS IdTicket;
END
GO

/* =====================================================================
   3. ÓRDENES DE TRABAJO
   ===================================================================== */

/* Crea una OT. El SLA se calcula según la prioridad. Si es correctiva,
   el nodo pasa a "En Mantenimiento". */
CREATE OR ALTER PROCEDURE dbo.sp_CrearOrdenTrabajo
    @IdNodo         INT,
    @IdTicket       INT = NULL,
    @Tipo           NVARCHAR(15),
    @Prioridad      CHAR(2),
    @Descripcion    NVARCHAR(1000),
    @IdCuadrilla    INT = NULL,
    @IdUsuarioCrea  INT
AS
BEGIN
    SET NOCOUNT ON;
    SET XACT_ABORT ON;
    DECLARE @Horas INT, @Ahora DATETIME2(0) = SYSDATETIME(), @IdOT INT;

    SELECT @Horas = HorasAtencion FROM dbo.ParametroSLA WHERE Severidad = @Prioridad;
    IF @Horas IS NULL
        THROW 50020, N'Prioridad no válida.', 1;
    IF NOT EXISTS (SELECT 1 FROM dbo.Nodo WHERE IdNodo = @IdNodo AND Activo = 1)
        THROW 50021, N'El nodo no existe o está dado de baja.', 1;

    BEGIN TRANSACTION;
        INSERT INTO dbo.OrdenTrabajo (IdNodo, IdTicket, Tipo, Prioridad, Estado, Descripcion,
                                      IdCuadrilla, IdUsuarioCrea, FechaCreacion, FechaLimiteSLA)
        VALUES (@IdNodo, @IdTicket, @Tipo, @Prioridad,
                CASE WHEN @IdCuadrilla IS NULL THEN N'Pendiente' ELSE N'Asignada' END,
                @Descripcion, @IdCuadrilla, @IdUsuarioCrea, @Ahora, DATEADD(HOUR, @Horas, @Ahora));

        SET @IdOT = CAST(SCOPE_IDENTITY() AS INT);

        IF @Tipo = N'Correctivo'
            UPDATE dbo.Nodo SET Estado = N'En Mantenimiento' WHERE IdNodo = @IdNodo;

        IF @IdTicket IS NOT NULL
            UPDATE dbo.Ticket SET Estado = N'En Atención' WHERE IdTicket = @IdTicket AND Estado = N'Abierto';
    COMMIT TRANSACTION;

    SELECT @IdOT AS IdOT;
END
GO

/* Cierra una OT (transacción). Solo un Supervisor de Mantenimiento o el
   Administrador. Si el nodo ya no tiene otras OT abiertas, vuelve a "Activo".
   Si la OT viene de un ticket, el ticket pasa a "Resuelto". */
CREATE OR ALTER PROCEDURE dbo.sp_CerrarOrdenTrabajo
    @IdOT           INT,
    @IdSupervisor   INT,
    @Diagnostico    NVARCHAR(1000)
AS
BEGIN
    SET NOCOUNT ON;
    SET XACT_ABORT ON;
    DECLARE @IdNodo INT, @Estado NVARCHAR(25), @IdTicket INT, @Ahora DATETIME2(0) = SYSDATETIME();

    IF @Diagnostico IS NULL OR LTRIM(RTRIM(@Diagnostico)) = N''
        THROW 50030, N'El diagnóstico es obligatorio para cerrar la OT.', 1;

    IF NOT EXISTS (SELECT 1 FROM dbo.Usuario u JOIN dbo.Rol r ON r.IdRol = u.IdRol
                   WHERE u.IdUsuario = @IdSupervisor AND u.Activo = 1
                     AND r.Nombre IN (N'Supervisor de Mantenimiento', N'Administrador'))
        THROW 50031, N'Solo un Supervisor de Mantenimiento o el Administrador puede cerrar una OT.', 1;

    BEGIN TRANSACTION;
        SELECT @IdNodo = IdNodo, @Estado = Estado, @IdTicket = IdTicket
        FROM dbo.OrdenTrabajo WITH (UPDLOCK, ROWLOCK)
        WHERE IdOT = @IdOT;

        IF @IdNodo IS NULL
            THROW 50032, N'La orden de trabajo no existe.', 1;
        IF @Estado IN (N'Cerrada', N'Cancelada')
            THROW 50033, N'La orden de trabajo ya está cerrada o cancelada.', 1;

        UPDATE dbo.OrdenTrabajo
        SET Estado = N'Cerrada', Diagnostico = @Diagnostico, IdSupervisorCierre = @IdSupervisor,
            FechaCierre = @Ahora, FechaInicio = ISNULL(FechaInicio, @Ahora)
        WHERE IdOT = @IdOT;

        IF NOT EXISTS (SELECT 1 FROM dbo.OrdenTrabajo
                       WHERE IdNodo = @IdNodo AND IdOT <> @IdOT
                         AND Estado NOT IN (N'Cerrada', N'Cancelada'))
            UPDATE dbo.Nodo SET Estado = N'Activo' WHERE IdNodo = @IdNodo;

        IF @IdTicket IS NOT NULL
            UPDATE dbo.Ticket SET Estado = N'Resuelto', FechaCierre = @Ahora
            WHERE IdTicket = @IdTicket AND Estado NOT IN (N'Resuelto', N'Cerrado');
    COMMIT TRANSACTION;
END
GO

/* =====================================================================
   4. INVENTARIO
   ===================================================================== */

/* Salida de repuesto (transacción). Exige una OT abierta y stock suficiente;
   si algo falla no cambia nada (ROLLBACK). Devuelve el stock restante. */
CREATE OR ALTER PROCEDURE dbo.sp_SalidaRepuesto
    @IdRepuesto     INT,
    @Cantidad       INT,
    @IdOT           INT,
    @IdUsuario      INT,
    @NumeroSerie    NVARCHAR(50) = NULL,
    @NumeroLote     NVARCHAR(30) = NULL,
    @Observacion    NVARCHAR(250) = NULL
AS
BEGIN
    SET NOCOUNT ON;
    SET XACT_ABORT ON;
    DECLARE @Stock INT, @EstadoOT NVARCHAR(25);

    IF @Cantidad IS NULL OR @Cantidad <= 0
        THROW 50040, N'La cantidad debe ser mayor que cero.', 1;

    BEGIN TRANSACTION;
        SELECT @EstadoOT = Estado FROM dbo.OrdenTrabajo WHERE IdOT = @IdOT;
        IF @EstadoOT IS NULL
            THROW 50041, N'Toda salida de repuesto requiere una orden de trabajo válida.', 1;
        IF @EstadoOT IN (N'Cerrada', N'Cancelada')
            THROW 50042, N'La orden de trabajo está cerrada o cancelada.', 1;

        SELECT @Stock = StockActual
        FROM dbo.Repuesto WITH (UPDLOCK, ROWLOCK)
        WHERE IdRepuesto = @IdRepuesto AND Activo = 1;

        IF @Stock IS NULL
            THROW 50043, N'El repuesto no existe.', 1;
        IF @Stock < @Cantidad
            THROW 50044, N'Stock insuficiente para la salida solicitada.', 1;

        UPDATE dbo.Repuesto SET StockActual = StockActual - @Cantidad WHERE IdRepuesto = @IdRepuesto;

        INSERT INTO dbo.MovimientoInventario (IdRepuesto, TipoMovimiento, Cantidad, IdOT, NumeroSerie,
                                              NumeroLote, IdUsuario, Observacion)
        VALUES (@IdRepuesto, N'Salida', @Cantidad, @IdOT, @NumeroSerie, @NumeroLote, @IdUsuario, @Observacion);
    COMMIT TRANSACTION;

    SELECT @Stock - @Cantidad AS StockActual;
END
GO

/* Entrada de repuesto al almacén (guía de remisión). */
CREATE OR ALTER PROCEDURE dbo.sp_EntradaRepuesto
    @IdRepuesto     INT,
    @Cantidad       INT,
    @IdUsuario      INT,
    @GuiaRemision   NVARCHAR(30) = NULL,
    @NumeroLote     NVARCHAR(30) = NULL,
    @Observacion    NVARCHAR(250) = NULL
AS
BEGIN
    SET NOCOUNT ON;
    SET XACT_ABORT ON;

    IF @Cantidad IS NULL OR @Cantidad <= 0
        THROW 50045, N'La cantidad debe ser mayor que cero.', 1;

    BEGIN TRANSACTION;
        UPDATE dbo.Repuesto SET StockActual = StockActual + @Cantidad
        WHERE IdRepuesto = @IdRepuesto AND Activo = 1;
        IF @@ROWCOUNT = 0
            THROW 50043, N'El repuesto no existe.', 1;

        INSERT INTO dbo.MovimientoInventario (IdRepuesto, TipoMovimiento, Cantidad, GuiaRemision,
                                              NumeroLote, IdUsuario, Observacion)
        VALUES (@IdRepuesto, N'Entrada', @Cantidad, @GuiaRemision, @NumeroLote, @IdUsuario, @Observacion);
    COMMIT TRANSACTION;

    SELECT StockActual FROM dbo.Repuesto WHERE IdRepuesto = @IdRepuesto;
END
GO

/* =====================================================================
   5. VISTAS PARA REPORTES (Módulo 6)
   ===================================================================== */

-- Repuestos en o bajo el punto de reorden
CREATE OR ALTER VIEW dbo.vw_RepuestosBajoReorden
AS
SELECT IdRepuesto, CodigoParte, Descripcion, Familia, StockActual, StockMinimo, PuntoReorden,
       CASE WHEN StockActual < StockMinimo THEN N'Stock bajo' ELSE N'Reordenar' END AS Alerta
FROM dbo.Repuesto
WHERE Activo = 1 AND StockActual <= PuntoReorden;
GO

-- MTTR (tiempo medio de reparación, en horas) por nodo, sobre OT correctivas cerradas
CREATE OR ALTER VIEW dbo.vw_MTTRPorNodo
AS
SELECT n.IdNodo, n.Codigo, n.Nombre,
       COUNT(*) AS OTCorrectivasCerradas,
       CAST(AVG(CAST(DATEDIFF(MINUTE, ot.FechaCreacion, ot.FechaCierre) AS DECIMAL(12,2))) / 60.0 AS DECIMAL(10,2)) AS MTTRHoras
FROM dbo.OrdenTrabajo ot
JOIN dbo.Nodo n ON n.IdNodo = ot.IdNodo
WHERE ot.Tipo = N'Correctivo' AND ot.Estado = N'Cerrada'
GROUP BY n.IdNodo, n.Codigo, n.Nombre;
GO

-- Semáforo de tickets abiertos según su SLA
CREATE OR ALTER VIEW dbo.vw_TicketsSLA
AS
SELECT t.IdTicket, t.Codigo, t.Severidad, t.Titulo, t.Estado, n.Codigo AS CodigoNodo,
       t.FechaApertura, t.FechaVencimientoSLA,
       CASE
           WHEN SYSDATETIME() > t.FechaVencimientoSLA THEN N'Vencido'
           WHEN DATEDIFF(MINUTE, SYSDATETIME(), t.FechaVencimientoSLA)
                <= 0.25 * DATEDIFF(MINUTE, t.FechaApertura, t.FechaVencimientoSLA) THEN N'Por vencer'
           ELSE N'En plazo'
       END AS EstadoSLA
FROM dbo.Ticket t
JOIN dbo.Nodo n ON n.IdNodo = t.IdNodo
WHERE t.Estado NOT IN (N'Resuelto', N'Cerrado');
GO

-- Datos de confiabilidad por nodo en un periodo [@Desde, @Hasta) para MTTR, MTBF y disponibilidad.
-- Fallas: OT correctivas creadas en el periodo. MinutosFuera: tiempo con una OT correctiva
-- abierta, recortado al periodo (las abiertas cuentan hasta @Hasta). MinutosReparacion:
-- duración de las correctivas creadas y cerradas dentro del periodo (así una falla que empezó
-- antes del periodo no suma al MTTR de un nodo con 0 fallas). El cálculo de los indicadores
-- lo hace ReporteService (capa de servicio).
CREATE OR ALTER FUNCTION dbo.fn_ConfiabilidadNodo (@Desde DATETIME2(0), @Hasta DATETIME2(0))
RETURNS TABLE
AS
RETURN
SELECT n.IdNodo, n.Codigo, n.Nombre, r.Nombre AS Region,
       COUNT(CASE WHEN ot.FechaCreacion >= @Desde AND ot.FechaCreacion < @Hasta THEN 1 END) AS Fallas,
       COUNT(CASE WHEN ot.Estado = N'Cerrada' AND ot.FechaCreacion >= @Desde AND ot.FechaCierre < @Hasta THEN 1 END) AS Reparadas,
       ISNULL(SUM(CASE WHEN ot.Estado = N'Cerrada' AND ot.FechaCreacion >= @Desde AND ot.FechaCierre < @Hasta
                       THEN DATEDIFF(MINUTE, ot.FechaCreacion, ot.FechaCierre) END), 0) AS MinutosReparacion,
       ISNULL(SUM(CASE WHEN ot.IdOT IS NOT NULL
                        AND ot.FechaCreacion < @Hasta
                        AND ISNULL(ot.FechaCierre, @Hasta) > @Desde
                       THEN DATEDIFF(MINUTE, GREATEST(ot.FechaCreacion, @Desde),
                                             LEAST(ISNULL(ot.FechaCierre, @Hasta), @Hasta)) END), 0) AS MinutosFuera
FROM dbo.Nodo n
JOIN dbo.Region r ON r.IdRegion = n.IdRegion
LEFT JOIN dbo.OrdenTrabajo ot
       ON ot.IdNodo = n.IdNodo
      AND ot.Tipo = N'Correctivo'
      AND ot.Estado <> N'Cancelada'
WHERE n.Activo = 1
GROUP BY n.IdNodo, n.Codigo, n.Nombre, r.Nombre;
GO

/* =====================================================================
   6. TRIGGERS DE AUDITORÍA (INSERT, UPDATE y DELETE)
   Guardan en dbo.Auditoria los valores anteriores y nuevos en JSON.
   El usuario de la aplicación se toma de SESSION_CONTEXT('usuario_app'),
   que la app fija al pedir la conexión (ConexionBD).
   ===================================================================== */

CREATE OR ALTER TRIGGER dbo.trg_Nodo_Auditoria
ON dbo.Nodo
AFTER INSERT, UPDATE, DELETE
AS
BEGIN
    SET NOCOUNT ON;
    IF NOT EXISTS (SELECT 1 FROM inserted) AND NOT EXISTS (SELECT 1 FROM deleted) RETURN;

    INSERT INTO dbo.Auditoria (Tabla, Operacion, IdRegistro, UsuarioApp, ValoresAnteriores, ValoresNuevos)
    SELECT N'Nodo',
           CASE WHEN i.IdNodo IS NOT NULL AND d.IdNodo IS NOT NULL THEN N'UPDATE'
                WHEN i.IdNodo IS NOT NULL THEN N'INSERT' ELSE N'DELETE' END,
           CONVERT(NVARCHAR(50), COALESCE(i.IdNodo, d.IdNodo)),
           CONVERT(NVARCHAR(50), SESSION_CONTEXT(N'usuario_app')),
           (SELECT x.* FROM deleted x WHERE x.IdNodo = d.IdNodo FOR JSON PATH, WITHOUT_ARRAY_WRAPPER),
           (SELECT x.* FROM inserted x WHERE x.IdNodo = i.IdNodo FOR JSON PATH, WITHOUT_ARRAY_WRAPPER)
    FROM inserted i
    FULL OUTER JOIN deleted d ON d.IdNodo = i.IdNodo;
END
GO

CREATE OR ALTER TRIGGER dbo.trg_OrdenTrabajo_Auditoria
ON dbo.OrdenTrabajo
AFTER INSERT, UPDATE, DELETE
AS
BEGIN
    SET NOCOUNT ON;
    IF NOT EXISTS (SELECT 1 FROM inserted) AND NOT EXISTS (SELECT 1 FROM deleted) RETURN;

    INSERT INTO dbo.Auditoria (Tabla, Operacion, IdRegistro, UsuarioApp, ValoresAnteriores, ValoresNuevos)
    SELECT N'OrdenTrabajo',
           CASE WHEN i.IdOT IS NOT NULL AND d.IdOT IS NOT NULL THEN N'UPDATE'
                WHEN i.IdOT IS NOT NULL THEN N'INSERT' ELSE N'DELETE' END,
           CONVERT(NVARCHAR(50), COALESCE(i.IdOT, d.IdOT)),
           CONVERT(NVARCHAR(50), SESSION_CONTEXT(N'usuario_app')),
           (SELECT x.* FROM deleted x WHERE x.IdOT = d.IdOT FOR JSON PATH, WITHOUT_ARRAY_WRAPPER),
           (SELECT x.* FROM inserted x WHERE x.IdOT = i.IdOT FOR JSON PATH, WITHOUT_ARRAY_WRAPPER)
    FROM inserted i
    FULL OUTER JOIN deleted d ON d.IdOT = i.IdOT;
END
GO

CREATE OR ALTER TRIGGER dbo.trg_Repuesto_Auditoria
ON dbo.Repuesto
AFTER INSERT, UPDATE, DELETE
AS
BEGIN
    SET NOCOUNT ON;
    IF NOT EXISTS (SELECT 1 FROM inserted) AND NOT EXISTS (SELECT 1 FROM deleted) RETURN;

    INSERT INTO dbo.Auditoria (Tabla, Operacion, IdRegistro, UsuarioApp, ValoresAnteriores, ValoresNuevos)
    SELECT N'Repuesto',
           CASE WHEN i.IdRepuesto IS NOT NULL AND d.IdRepuesto IS NOT NULL THEN N'UPDATE'
                WHEN i.IdRepuesto IS NOT NULL THEN N'INSERT' ELSE N'DELETE' END,
           CONVERT(NVARCHAR(50), COALESCE(i.IdRepuesto, d.IdRepuesto)),
           CONVERT(NVARCHAR(50), SESSION_CONTEXT(N'usuario_app')),
           (SELECT x.* FROM deleted x WHERE x.IdRepuesto = d.IdRepuesto FOR JSON PATH, WITHOUT_ARRAY_WRAPPER),
           (SELECT x.* FROM inserted x WHERE x.IdRepuesto = i.IdRepuesto FOR JSON PATH, WITHOUT_ARRAY_WRAPPER)
    FROM inserted i
    FULL OUTER JOIN deleted d ON d.IdRepuesto = i.IdRepuesto;
END
GO

CREATE OR ALTER TRIGGER dbo.trg_Ticket_Auditoria
ON dbo.Ticket
AFTER INSERT, UPDATE, DELETE
AS
BEGIN
    SET NOCOUNT ON;
    IF NOT EXISTS (SELECT 1 FROM inserted) AND NOT EXISTS (SELECT 1 FROM deleted) RETURN;

    INSERT INTO dbo.Auditoria (Tabla, Operacion, IdRegistro, UsuarioApp, ValoresAnteriores, ValoresNuevos)
    SELECT N'Ticket',
           CASE WHEN i.IdTicket IS NOT NULL AND d.IdTicket IS NOT NULL THEN N'UPDATE'
                WHEN i.IdTicket IS NOT NULL THEN N'INSERT' ELSE N'DELETE' END,
           CONVERT(NVARCHAR(50), COALESCE(i.IdTicket, d.IdTicket)),
           CONVERT(NVARCHAR(50), SESSION_CONTEXT(N'usuario_app')),
           (SELECT x.* FROM deleted x WHERE x.IdTicket = d.IdTicket FOR JSON PATH, WITHOUT_ARRAY_WRAPPER),
           (SELECT x.* FROM inserted x WHERE x.IdTicket = i.IdTicket FOR JSON PATH, WITHOUT_ARRAY_WRAPPER)
    FROM inserted i
    FULL OUTER JOIN deleted d ON d.IdTicket = i.IdTicket;
END
GO

/* =====================================================================
   7. REGLAS DE INTEGRIDAD
   ===================================================================== */

/* OPT-32: un nodo con OT abiertas no puede darse de baja (Activo 1 -> 0),
   aunque el UPDATE venga de otra herramienta distinta de la aplicación. */
CREATE OR ALTER TRIGGER dbo.trg_Nodo_ValidarBaja
ON dbo.Nodo
AFTER UPDATE
AS
BEGIN
    SET NOCOUNT ON;
    IF NOT UPDATE(Activo) RETURN;

    IF EXISTS (
        SELECT 1
        FROM inserted i
        JOIN deleted d ON d.IdNodo = i.IdNodo
        WHERE d.Activo = 1 AND i.Activo = 0
          AND EXISTS (SELECT 1 FROM dbo.OrdenTrabajo ot
                      WHERE ot.IdNodo = i.IdNodo
                        AND ot.Estado NOT IN (N'Cerrada', N'Cancelada'))
    )
    BEGIN
        THROW 50031, N'No se puede dar de baja un nodo con órdenes de trabajo abiertas.', 1;
    END
END
GO

PRINT N'Procedimientos, vistas y triggers creados correctamente.';
GO
