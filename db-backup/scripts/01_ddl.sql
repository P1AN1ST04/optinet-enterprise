/* =====================================================================
   OptiNet Enterprise - Script DDL
   Motor: Microsoft SQL Server 2025
   Curso: Ingeniería de Software CIB02 - FIEE UNI 2026-II
   Tarea Linear: OPT-6

   Crea la base de datos OptiNetDB en 3FN con sus tablas, claves
   primarias, claves foráneas, restricciones CHECK e índices.
   Ejecutar completo en SSMS (F5). Si la BD existe, se elimina y se
   vuelve a crear.
   ===================================================================== */

USE master;
GO

IF DB_ID(N'OptiNetDB') IS NOT NULL
BEGIN
    ALTER DATABASE OptiNetDB SET SINGLE_USER WITH ROLLBACK IMMEDIATE;
    DROP DATABASE OptiNetDB;
END
GO

CREATE DATABASE OptiNetDB;
GO

USE OptiNetDB;
GO

/* ---------------------------------------------------------------------
   1. TABLAS MAESTRAS
   --------------------------------------------------------------------- */

CREATE TABLE dbo.Region (
    IdRegion        INT IDENTITY(1,1)  NOT NULL,
    Nombre          NVARCHAR(60)       NOT NULL,
    CONSTRAINT PK_Region PRIMARY KEY (IdRegion),
    CONSTRAINT UQ_Region_Nombre UNIQUE (Nombre)
);
GO

CREATE TABLE dbo.Rol (
    IdRol           INT IDENTITY(1,1)  NOT NULL,
    Nombre          NVARCHAR(50)       NOT NULL,
    Descripcion     NVARCHAR(250)      NULL,
    CONSTRAINT PK_Rol PRIMARY KEY (IdRol),
    CONSTRAINT UQ_Rol_Nombre UNIQUE (Nombre)
);
GO

-- Horas máximas de atención por severidad (P1 a P4)
CREATE TABLE dbo.ParametroSLA (
    Severidad       CHAR(2)            NOT NULL,
    Descripcion     NVARCHAR(30)       NOT NULL,
    HorasAtencion   INT                NOT NULL,
    CONSTRAINT PK_ParametroSLA PRIMARY KEY (Severidad),
    CONSTRAINT CK_ParametroSLA_Severidad CHECK (Severidad IN ('P1','P2','P3','P4')),
    CONSTRAINT CK_ParametroSLA_Horas CHECK (HorasAtencion > 0)
);
GO

CREATE TABLE dbo.Cuadrilla (
    IdCuadrilla     INT IDENTITY(1,1)  NOT NULL,
    Nombre          NVARCHAR(60)       NOT NULL,
    IdRegion        INT                NOT NULL,
    Disponible      BIT                NOT NULL CONSTRAINT DF_Cuadrilla_Disponible DEFAULT (1),
    Activo          BIT                NOT NULL CONSTRAINT DF_Cuadrilla_Activo DEFAULT (1),
    CONSTRAINT PK_Cuadrilla PRIMARY KEY (IdCuadrilla),
    CONSTRAINT UQ_Cuadrilla_Nombre UNIQUE (Nombre),
    CONSTRAINT FK_Cuadrilla_Region FOREIGN KEY (IdRegion) REFERENCES dbo.Region (IdRegion)
);
GO

/* ---------------------------------------------------------------------
   2. SEGURIDAD: USUARIOS, ROLES Y LOG DE ACCESOS (Módulo 1)
   --------------------------------------------------------------------- */

CREATE TABLE dbo.Usuario (
    IdUsuario         INT IDENTITY(1,1)  NOT NULL,
    NombreUsuario     NVARCHAR(50)       NOT NULL,
    PasswordHash      NVARCHAR(60)       NOT NULL,   -- hash BCrypt (costo 12)
    NombreCompleto    NVARCHAR(120)      NOT NULL,
    Email             NVARCHAR(120)      NULL,
    IdRol             INT                NOT NULL,
    IdCuadrilla       INT                NULL,       -- solo técnicos de campo
    IntentosFallidos  TINYINT            NOT NULL CONSTRAINT DF_Usuario_Intentos DEFAULT (0),
    Bloqueado         BIT                NOT NULL CONSTRAINT DF_Usuario_Bloqueado DEFAULT (0),
    Activo            BIT                NOT NULL CONSTRAINT DF_Usuario_Activo DEFAULT (1),
    FechaCreacion     DATETIME2(0)       NOT NULL CONSTRAINT DF_Usuario_FechaCreacion DEFAULT (SYSDATETIME()),
    UltimoAcceso      DATETIME2(0)       NULL,
    CONSTRAINT PK_Usuario PRIMARY KEY (IdUsuario),
    CONSTRAINT UQ_Usuario_NombreUsuario UNIQUE (NombreUsuario),
    CONSTRAINT FK_Usuario_Rol FOREIGN KEY (IdRol) REFERENCES dbo.Rol (IdRol),
    CONSTRAINT FK_Usuario_Cuadrilla FOREIGN KEY (IdCuadrilla) REFERENCES dbo.Cuadrilla (IdCuadrilla),
    CONSTRAINT CK_Usuario_Intentos CHECK (IntentosFallidos BETWEEN 0 AND 3)
);
GO

CREATE TABLE dbo.LogAcceso (
    IdLog             BIGINT IDENTITY(1,1) NOT NULL,
    IdUsuario         INT                  NULL,     -- NULL si el usuario no existe
    NombreUsuario     NVARCHAR(50)         NOT NULL, -- lo que se escribió en el login
    FechaHora         DATETIME2(0)         NOT NULL CONSTRAINT DF_LogAcceso_FechaHora DEFAULT (SYSDATETIME()),
    Exitoso           BIT                  NOT NULL,
    Detalle           NVARCHAR(200)        NULL,
    EquipoCliente     NVARCHAR(100)        NULL,
    CONSTRAINT PK_LogAcceso PRIMARY KEY (IdLog),
    CONSTRAINT FK_LogAcceso_Usuario FOREIGN KEY (IdUsuario) REFERENCES dbo.Usuario (IdUsuario)
);
GO

/* ---------------------------------------------------------------------
   3. INFRAESTRUCTURA: NODOS / ESTACIONES BASE (Módulo 2)
   --------------------------------------------------------------------- */

CREATE TABLE dbo.Nodo (
    IdNodo            INT IDENTITY(1,1)  NOT NULL,
    Codigo            NVARCHAR(20)       NOT NULL,   -- ej. EB-LIM-001
    Nombre            NVARCHAR(100)      NOT NULL,
    IdRegion          INT                NOT NULL,
    TipoNodo          NVARCHAR(30)       NOT NULL,
    Tecnologia        NVARCHAR(20)       NOT NULL,
    Latitud           DECIMAL(9,6)       NOT NULL,
    Longitud          DECIMAL(9,6)       NOT NULL,
    Altitud           DECIMAL(7,2)       NULL,       -- m.s.n.m.
    AlturaTorre       DECIMAL(5,2)       NULL,       -- metros
    TipoEnergia       NVARCHAR(30)       NOT NULL,
    Estado            NVARCHAR(20)       NOT NULL CONSTRAINT DF_Nodo_Estado DEFAULT (N'Activo'),
    FechaInstalacion  DATE               NULL,
    FechaRegistro     DATETIME2(0)       NOT NULL CONSTRAINT DF_Nodo_FechaRegistro DEFAULT (SYSDATETIME()),
    Activo            BIT                NOT NULL CONSTRAINT DF_Nodo_Activo DEFAULT (1),  -- baja lógica
    CONSTRAINT PK_Nodo PRIMARY KEY (IdNodo),
    CONSTRAINT UQ_Nodo_Codigo UNIQUE (Codigo),
    CONSTRAINT FK_Nodo_Region FOREIGN KEY (IdRegion) REFERENCES dbo.Region (IdRegion),
    CONSTRAINT CK_Nodo_TipoNodo CHECK (TipoNodo IN (N'Torre Autosoportada', N'Torre Ventada', N'Monopolo', N'Nodo de Fibra', N'Enlace Microondas')),
    CONSTRAINT CK_Nodo_Tecnologia CHECK (Tecnologia IN (N'3G', N'LTE', N'LTE/5G NR', N'5G NR', N'Microondas', N'Fibra Óptica')),
    CONSTRAINT CK_Nodo_Latitud CHECK (Latitud BETWEEN -90 AND 90),
    CONSTRAINT CK_Nodo_Longitud CHECK (Longitud BETWEEN -180 AND 180),
    CONSTRAINT CK_Nodo_AlturaTorre CHECK (AlturaTorre IS NULL OR AlturaTorre > 0),
    CONSTRAINT CK_Nodo_TipoEnergia CHECK (TipoEnergia IN (N'Red Comercial', N'Grupo Electrógeno', N'Paneles Solares', N'Híbrido')),
    CONSTRAINT CK_Nodo_Estado CHECK (Estado IN (N'Activo', N'En Mantenimiento', N'Fuera de Servicio'))
);
GO

/* ---------------------------------------------------------------------
   4. NOC: TICKETS DE INCIDENCIAS P1-P4 (Módulo 5)
   --------------------------------------------------------------------- */

CREATE TABLE dbo.Ticket (
    IdTicket            INT IDENTITY(1,1)  NOT NULL,
    Codigo              AS (CONVERT(NVARCHAR(12), N'TCK-' + RIGHT(N'000000' + CONVERT(NVARCHAR(10), IdTicket), 6))) PERSISTED,
    IdNodo              INT                NOT NULL,
    Titulo              NVARCHAR(150)      NOT NULL,
    Descripcion         NVARCHAR(1000)     NULL,
    Severidad           CHAR(2)            NOT NULL,
    Estado              NVARCHAR(20)       NOT NULL CONSTRAINT DF_Ticket_Estado DEFAULT (N'Abierto'),
    FechaApertura       DATETIME2(0)       NOT NULL CONSTRAINT DF_Ticket_FechaApertura DEFAULT (SYSDATETIME()),
    FechaVencimientoSLA DATETIME2(0)       NOT NULL,
    FechaCierre         DATETIME2(0)       NULL,
    IdUsuarioRegistra   INT                NOT NULL,
    IdUsuarioAsignado   INT                NULL,
    CONSTRAINT PK_Ticket PRIMARY KEY (IdTicket),
    CONSTRAINT FK_Ticket_Nodo FOREIGN KEY (IdNodo) REFERENCES dbo.Nodo (IdNodo),
    CONSTRAINT FK_Ticket_ParametroSLA FOREIGN KEY (Severidad) REFERENCES dbo.ParametroSLA (Severidad),
    CONSTRAINT FK_Ticket_UsuarioRegistra FOREIGN KEY (IdUsuarioRegistra) REFERENCES dbo.Usuario (IdUsuario),
    CONSTRAINT FK_Ticket_UsuarioAsignado FOREIGN KEY (IdUsuarioAsignado) REFERENCES dbo.Usuario (IdUsuario),
    CONSTRAINT CK_Ticket_Estado CHECK (Estado IN (N'Abierto', N'En Atención', N'Escalado', N'Resuelto', N'Cerrado')),
    CONSTRAINT CK_Ticket_Fechas CHECK (FechaVencimientoSLA > FechaApertura AND (FechaCierre IS NULL OR FechaCierre >= FechaApertura))
);
GO

/* ---------------------------------------------------------------------
   5. MANTENIMIENTO: ÓRDENES DE TRABAJO (Módulo 3)
   --------------------------------------------------------------------- */

CREATE TABLE dbo.OrdenTrabajo (
    IdOT                INT IDENTITY(1,1)  NOT NULL,
    Codigo              AS (CONVERT(NVARCHAR(12), N'OT-' + RIGHT(N'000000' + CONVERT(NVARCHAR(10), IdOT), 6))) PERSISTED,
    IdNodo              INT                NOT NULL,
    IdTicket            INT                NULL,       -- OT correctiva originada por un ticket
    Tipo                NVARCHAR(15)       NOT NULL,
    Prioridad           CHAR(2)            NOT NULL,
    Estado              NVARCHAR(25)       NOT NULL CONSTRAINT DF_OT_Estado DEFAULT (N'Pendiente'),
    Descripcion         NVARCHAR(1000)     NOT NULL,
    Diagnostico         NVARCHAR(1000)     NULL,       -- se registra al cerrar
    IdCuadrilla         INT                NULL,
    IdUsuarioCrea       INT                NOT NULL,
    IdSupervisorCierre  INT                NULL,
    FechaCreacion       DATETIME2(0)       NOT NULL CONSTRAINT DF_OT_FechaCreacion DEFAULT (SYSDATETIME()),
    FechaLimiteSLA      DATETIME2(0)       NOT NULL,
    FechaInicio         DATETIME2(0)       NULL,
    FechaCierre         DATETIME2(0)       NULL,
    CONSTRAINT PK_OrdenTrabajo PRIMARY KEY (IdOT),
    CONSTRAINT FK_OT_Nodo FOREIGN KEY (IdNodo) REFERENCES dbo.Nodo (IdNodo),
    CONSTRAINT FK_OT_Ticket FOREIGN KEY (IdTicket) REFERENCES dbo.Ticket (IdTicket),
    CONSTRAINT FK_OT_ParametroSLA FOREIGN KEY (Prioridad) REFERENCES dbo.ParametroSLA (Severidad),
    CONSTRAINT FK_OT_Cuadrilla FOREIGN KEY (IdCuadrilla) REFERENCES dbo.Cuadrilla (IdCuadrilla),
    CONSTRAINT FK_OT_UsuarioCrea FOREIGN KEY (IdUsuarioCrea) REFERENCES dbo.Usuario (IdUsuario),
    CONSTRAINT FK_OT_SupervisorCierre FOREIGN KEY (IdSupervisorCierre) REFERENCES dbo.Usuario (IdUsuario),
    CONSTRAINT CK_OT_Tipo CHECK (Tipo IN (N'Preventivo', N'Correctivo')),
    CONSTRAINT CK_OT_Estado CHECK (Estado IN (N'Pendiente', N'Asignada', N'En Proceso', N'En Espera de Materiales', N'Cerrada', N'Cancelada')),
    CONSTRAINT CK_OT_Fechas CHECK (FechaLimiteSLA > FechaCreacion
                                   AND (FechaInicio IS NULL OR FechaInicio >= FechaCreacion)
                                   AND (FechaCierre IS NULL OR FechaCierre >= FechaCreacion)),
    -- Una OT cerrada debe tener diagnóstico, supervisor y fecha de cierre
    CONSTRAINT CK_OT_Cierre CHECK (Estado <> N'Cerrada'
                                   OR (Diagnostico IS NOT NULL AND IdSupervisorCierre IS NOT NULL AND FechaCierre IS NOT NULL))
);
GO

/* ---------------------------------------------------------------------
   6. INVENTARIO DE REPUESTOS (Módulo 4)
   --------------------------------------------------------------------- */

CREATE TABLE dbo.Repuesto (
    IdRepuesto        INT IDENTITY(1,1)  NOT NULL,
    CodigoParte       NVARCHAR(30)       NOT NULL,   -- ej. SFP-10G-LR
    Descripcion       NVARCHAR(150)      NOT NULL,
    Familia           NVARCHAR(40)       NOT NULL,
    UnidadMedida      NVARCHAR(10)       NOT NULL CONSTRAINT DF_Repuesto_Unidad DEFAULT (N'und'),
    StockActual       INT                NOT NULL CONSTRAINT DF_Repuesto_Stock DEFAULT (0),
    StockMinimo       INT                NOT NULL,
    PuntoReorden      INT                NOT NULL,
    CostoUnitario     DECIMAL(10,2)      NOT NULL CONSTRAINT DF_Repuesto_Costo DEFAULT (0),
    Activo            BIT                NOT NULL CONSTRAINT DF_Repuesto_Activo DEFAULT (1),
    CONSTRAINT PK_Repuesto PRIMARY KEY (IdRepuesto),
    CONSTRAINT UQ_Repuesto_CodigoParte UNIQUE (CodigoParte),
    CONSTRAINT CK_Repuesto_Familia CHECK (Familia IN (N'Módulos Ópticos', N'Radio y RF', N'Banda Base', N'Energía', N'Cableado y Conectores', N'Antenas')),
    CONSTRAINT CK_Repuesto_Stock CHECK (StockActual >= 0),
    CONSTRAINT CK_Repuesto_Minimo CHECK (StockMinimo >= 0 AND PuntoReorden >= StockMinimo),
    CONSTRAINT CK_Repuesto_Costo CHECK (CostoUnitario >= 0)
);
GO

CREATE TABLE dbo.MovimientoInventario (
    IdMovimiento      INT IDENTITY(1,1)  NOT NULL,
    IdRepuesto        INT                NOT NULL,
    TipoMovimiento    NVARCHAR(10)       NOT NULL,
    Cantidad          INT                NOT NULL,
    IdOT              INT                NULL,       -- obligatorio en salidas
    NumeroLote        NVARCHAR(30)       NULL,
    NumeroSerie       NVARCHAR(50)       NULL,
    GuiaRemision      NVARCHAR(30)       NULL,       -- en entradas
    IdUsuario         INT                NOT NULL,
    Fecha             DATETIME2(0)       NOT NULL CONSTRAINT DF_Movimiento_Fecha DEFAULT (SYSDATETIME()),
    Observacion       NVARCHAR(250)      NULL,
    CONSTRAINT PK_MovimientoInventario PRIMARY KEY (IdMovimiento),
    CONSTRAINT FK_Movimiento_Repuesto FOREIGN KEY (IdRepuesto) REFERENCES dbo.Repuesto (IdRepuesto),
    CONSTRAINT FK_Movimiento_OT FOREIGN KEY (IdOT) REFERENCES dbo.OrdenTrabajo (IdOT),
    CONSTRAINT FK_Movimiento_Usuario FOREIGN KEY (IdUsuario) REFERENCES dbo.Usuario (IdUsuario),
    CONSTRAINT CK_Movimiento_Tipo CHECK (TipoMovimiento IN (N'Entrada', N'Salida', N'Ajuste')),
    CONSTRAINT CK_Movimiento_Cantidad CHECK (Cantidad > 0),
    -- Regla de negocio: ningún repuesto sale del almacén sin una OT
    CONSTRAINT CK_Movimiento_SalidaConOT CHECK (TipoMovimiento <> N'Salida' OR IdOT IS NOT NULL)
);
GO

/* ---------------------------------------------------------------------
   7. AUDITORÍA (Módulo 6) - la llenan los triggers de 02_sp_triggers.sql
   --------------------------------------------------------------------- */

CREATE TABLE dbo.Auditoria (
    IdAuditoria        BIGINT IDENTITY(1,1) NOT NULL,
    Tabla              NVARCHAR(50)         NOT NULL,
    Operacion          NVARCHAR(10)         NOT NULL,
    IdRegistro         NVARCHAR(50)         NOT NULL,
    UsuarioBD          NVARCHAR(128)        NOT NULL CONSTRAINT DF_Auditoria_UsuarioBD DEFAULT (SUSER_SNAME()),
    UsuarioApp         NVARCHAR(50)         NULL,   -- se toma de SESSION_CONTEXT('usuario_app')
    Fecha              DATETIME2(0)         NOT NULL CONSTRAINT DF_Auditoria_Fecha DEFAULT (SYSDATETIME()),
    ValoresAnteriores  NVARCHAR(MAX)        NULL,   -- JSON
    ValoresNuevos      NVARCHAR(MAX)        NULL,   -- JSON
    CONSTRAINT PK_Auditoria PRIMARY KEY (IdAuditoria),
    CONSTRAINT CK_Auditoria_Operacion CHECK (Operacion IN (N'INSERT', N'UPDATE', N'DELETE'))
);
GO

/* ---------------------------------------------------------------------
   8. ÍNDICES PARA CONSULTAS FRECUENTES
   --------------------------------------------------------------------- */

CREATE INDEX IX_Nodo_Region      ON dbo.Nodo (IdRegion);
CREATE INDEX IX_Nodo_Estado      ON dbo.Nodo (Estado) INCLUDE (Codigo, Nombre);
CREATE INDEX IX_OT_Nodo_Estado   ON dbo.OrdenTrabajo (IdNodo, Estado);
CREATE INDEX IX_OT_Estado        ON dbo.OrdenTrabajo (Estado) INCLUDE (FechaLimiteSLA);
CREATE INDEX IX_Ticket_Estado    ON dbo.Ticket (Estado, Severidad) INCLUDE (FechaVencimientoSLA);
CREATE INDEX IX_Ticket_Nodo      ON dbo.Ticket (IdNodo);
CREATE INDEX IX_Movimiento_Rep   ON dbo.MovimientoInventario (IdRepuesto, Fecha);
CREATE INDEX IX_Movimiento_OT    ON dbo.MovimientoInventario (IdOT);
CREATE INDEX IX_LogAcceso_Fecha  ON dbo.LogAcceso (FechaHora);
CREATE INDEX IX_Auditoria_Tabla  ON dbo.Auditoria (Tabla, Fecha);
GO

PRINT N'OptiNetDB creada correctamente.';
GO
