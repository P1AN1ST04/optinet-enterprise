package edu.uni.optinet.datos.impl;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import edu.uni.optinet.datos.ConexionBD;
import edu.uni.optinet.datos.OrdenTrabajoDAO;
import edu.uni.optinet.modelo.Cuadrilla;
import edu.uni.optinet.modelo.OrdenTrabajo;

/**
 * Implementación JDBC de OrdenTrabajoDAO. La creación y el cierre usan los
 * procedimientos almacenados transaccionales.
 */
public class OrdenTrabajoDAOImpl implements OrdenTrabajoDAO {

    private static final String SQL_BASE =
            "SELECT ot.IdOT, ot.Codigo, ot.IdNodo, n.Codigo AS CodigoNodo, n.Nombre AS NombreNodo, ot.IdTicket, "
            + "ot.Tipo, ot.Prioridad, ot.Estado, ot.Descripcion, ot.Diagnostico, ot.IdCuadrilla, c.Nombre AS Cuadrilla, "
            + "ot.FechaCreacion, ot.FechaLimiteSLA, ot.FechaInicio, ot.FechaCierre "
            + "FROM dbo.OrdenTrabajo ot "
            + "JOIN dbo.Nodo n ON n.IdNodo = ot.IdNodo "
            + "LEFT JOIN dbo.Cuadrilla c ON c.IdCuadrilla = ot.IdCuadrilla ";

    private static final String SQL_LISTAR = SQL_BASE
            + "WHERE (? IS NULL OR ot.Estado = ?) "
            + "AND (? = 0 OR ot.Estado NOT IN (N'Cerrada', N'Cancelada')) "
            + "AND (? IS NULL OR ot.IdCuadrilla = ?) "
            + "ORDER BY CASE WHEN ot.Estado IN (N'Cerrada', N'Cancelada') THEN 1 ELSE 0 END, "
            + "ot.Prioridad, ot.FechaLimiteSLA";

    private static final String SQL_POR_ID = SQL_BASE + "WHERE ot.IdOT = ?";

    private static final String SQL_CREAR = "{call dbo.sp_CrearOrdenTrabajo(?, ?, ?, ?, ?, ?, ?)}";
    private static final String SQL_CERRAR = "{call dbo.sp_CerrarOrdenTrabajo(?, ?, ?)}";

    private static final String SQL_ASIGNAR =
            "UPDATE dbo.OrdenTrabajo SET IdCuadrilla = ?, "
            + "Estado = CASE WHEN Estado = N'Pendiente' THEN N'Asignada' ELSE Estado END "
            + "WHERE IdOT = ?";

    private static final String SQL_CAMBIAR_ESTADO =
            "UPDATE dbo.OrdenTrabajo SET Estado = ?, "
            + "FechaInicio = CASE WHEN ? = N'En Proceso' AND FechaInicio IS NULL THEN SYSDATETIME() ELSE FechaInicio END "
            + "WHERE IdOT = ?";

    private static final String SQL_ID_NODO = "SELECT IdNodo FROM dbo.Nodo WHERE Codigo = ? AND Activo = 1";

    private static final String SQL_CUADRILLAS =
            "SELECT c.IdCuadrilla, c.Nombre, r.Nombre AS Region FROM dbo.Cuadrilla c "
            + "JOIN dbo.Region r ON r.IdRegion = c.IdRegion WHERE c.Activo = 1 ORDER BY c.Nombre";

    @Override
    public List<OrdenTrabajo> listar(String estado, boolean soloAbiertas, Integer idCuadrilla) throws SQLException {
        List<OrdenTrabajo> lista = new ArrayList<>();
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(SQL_LISTAR)) {
            ps.setString(1, estado);
            ps.setString(2, estado);
            ps.setInt(3, soloAbiertas ? 1 : 0);
            setEnteroONulo(ps, 4, idCuadrilla);
            setEnteroONulo(ps, 5, idCuadrilla);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
        }
        return lista;
    }

    @Override
    public Optional<OrdenTrabajo> buscarPorId(int idOT) throws SQLException {
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(SQL_POR_ID)) {
            ps.setInt(1, idOT);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public int crear(OrdenTrabajo ot, int idUsuarioCrea) throws SQLException {
        try (Connection con = ConexionBD.obtener();
             CallableStatement cs = con.prepareCall(SQL_CREAR)) {
            cs.setInt(1, ot.getIdNodo());
            setEnteroONulo(cs, 2, ot.getIdTicket());
            cs.setString(3, ot.getTipo());
            cs.setString(4, ot.getPrioridad());
            cs.setString(5, ot.getDescripcion());
            setEnteroONulo(cs, 6, ot.getIdCuadrilla());
            cs.setInt(7, idUsuarioCrea);
            try (ResultSet rs = cs.executeQuery()) {
                return rs.next() ? rs.getInt("IdOT") : 0;
            }
        }
    }

    @Override
    public void asignarCuadrilla(int idOT, int idCuadrilla) throws SQLException {
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(SQL_ASIGNAR)) {
            ps.setInt(1, idCuadrilla);
            ps.setInt(2, idOT);
            ps.executeUpdate();
        }
    }

    @Override
    public void cambiarEstado(int idOT, String nuevoEstado) throws SQLException {
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(SQL_CAMBIAR_ESTADO)) {
            ps.setString(1, nuevoEstado);
            ps.setString(2, nuevoEstado);
            ps.setInt(3, idOT);
            ps.executeUpdate();
        }
    }

    @Override
    public void cerrar(int idOT, int idSupervisor, String diagnostico) throws SQLException {
        try (Connection con = ConexionBD.obtener();
             CallableStatement cs = con.prepareCall(SQL_CERRAR)) {
            cs.setInt(1, idOT);
            cs.setInt(2, idSupervisor);
            cs.setString(3, diagnostico);
            cs.execute();
        }
    }

    @Override
    public Optional<Integer> buscarIdNodoPorCodigo(String codigo) throws SQLException {
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(SQL_ID_NODO)) {
            ps.setString(1, codigo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(rs.getInt(1)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Cuadrilla> listarCuadrillas() throws SQLException {
        List<Cuadrilla> lista = new ArrayList<>();
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(SQL_CUADRILLAS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new Cuadrilla(rs.getInt("IdCuadrilla"), rs.getString("Nombre"), rs.getString("Region")));
            }
        }
        return lista;
    }

    private static OrdenTrabajo mapear(ResultSet rs) throws SQLException {
        OrdenTrabajo ot = new OrdenTrabajo();
        ot.setIdOT(rs.getInt("IdOT"));
        ot.setCodigo(rs.getString("Codigo"));
        ot.setIdNodo(rs.getInt("IdNodo"));
        ot.setCodigoNodo(rs.getString("CodigoNodo"));
        ot.setNombreNodo(rs.getString("NombreNodo"));
        int idTicket = rs.getInt("IdTicket");
        ot.setIdTicket(rs.wasNull() ? null : idTicket);
        ot.setTipo(rs.getString("Tipo"));
        ot.setPrioridad(rs.getString("Prioridad"));
        ot.setEstado(rs.getString("Estado"));
        ot.setDescripcion(rs.getString("Descripcion"));
        ot.setDiagnostico(rs.getString("Diagnostico"));
        int idCuadrilla = rs.getInt("IdCuadrilla");
        ot.setIdCuadrilla(rs.wasNull() ? null : idCuadrilla);
        ot.setCuadrilla(rs.getString("Cuadrilla"));
        ot.setFechaCreacion(fecha(rs, "FechaCreacion"));
        ot.setFechaLimiteSLA(fecha(rs, "FechaLimiteSLA"));
        ot.setFechaInicio(fecha(rs, "FechaInicio"));
        ot.setFechaCierre(fecha(rs, "FechaCierre"));
        return ot;
    }

    private static LocalDateTime fecha(ResultSet rs, String columna) throws SQLException {
        Timestamp ts = rs.getTimestamp(columna);
        return ts == null ? null : ts.toLocalDateTime();
    }

    private static void setEnteroONulo(PreparedStatement ps, int i, Integer valor) throws SQLException {
        if (valor == null) {
            ps.setNull(i, Types.INTEGER);
        } else {
            ps.setInt(i, valor);
        }
    }
}
