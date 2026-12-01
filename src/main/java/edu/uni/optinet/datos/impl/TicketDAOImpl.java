package edu.uni.optinet.datos.impl;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import edu.uni.optinet.datos.ConexionBD;
import edu.uni.optinet.datos.TicketDAO;
import edu.uni.optinet.modelo.Ticket;

/**
 * Implementación JDBC de TicketDAO.
 */
public class TicketDAOImpl implements TicketDAO {

    private static final String SQL_LISTAR =
            "SELECT t.IdTicket, t.Codigo, t.IdNodo, n.Codigo AS CodigoNodo, t.Titulo, t.Descripcion, t.Severidad, "
            + "t.Estado, t.FechaApertura, t.FechaVencimientoSLA, t.FechaCierre, u.NombreUsuario "
            + "FROM dbo.Ticket t "
            + "JOIN dbo.Nodo n ON n.IdNodo = t.IdNodo "
            + "JOIN dbo.Usuario u ON u.IdUsuario = t.IdUsuarioRegistra "
            + "WHERE (? IS NULL OR t.Severidad = ?) "
            + "AND (? = 0 OR t.Estado NOT IN (N'Resuelto', N'Cerrado')) "
            + "ORDER BY CASE WHEN t.Estado IN (N'Resuelto', N'Cerrado') THEN 1 ELSE 0 END, "
            + "t.Severidad, t.FechaVencimientoSLA";

    private static final String SQL_REGISTRAR = "{call dbo.sp_RegistrarTicket(?, ?, ?, ?, ?)}";

    private static final String SQL_CAMBIAR_ESTADO =
            "UPDATE dbo.Ticket SET Estado = ?, "
            + "FechaCierre = CASE WHEN ? IN (N'Resuelto', N'Cerrado') THEN ISNULL(FechaCierre, SYSDATETIME()) "
            + "ELSE NULL END WHERE IdTicket = ?";

    @Override
    public List<Ticket> listar(String severidad, boolean soloAbiertos) throws SQLException {
        List<Ticket> lista = new ArrayList<>();
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(SQL_LISTAR)) {
            ps.setString(1, severidad);
            ps.setString(2, severidad);
            ps.setInt(3, soloAbiertos ? 1 : 0);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Ticket t = new Ticket();
                    t.setIdTicket(rs.getInt("IdTicket"));
                    t.setCodigo(rs.getString("Codigo"));
                    t.setIdNodo(rs.getInt("IdNodo"));
                    t.setCodigoNodo(rs.getString("CodigoNodo"));
                    t.setTitulo(rs.getString("Titulo"));
                    t.setDescripcion(rs.getString("Descripcion"));
                    t.setSeveridad(rs.getString("Severidad"));
                    t.setEstado(rs.getString("Estado"));
                    t.setFechaApertura(fecha(rs, "FechaApertura"));
                    t.setFechaVencimientoSLA(fecha(rs, "FechaVencimientoSLA"));
                    t.setFechaCierre(fecha(rs, "FechaCierre"));
                    t.setRegistradoPor(rs.getString("NombreUsuario"));
                    lista.add(t);
                }
            }
        }
        return lista;
    }

    @Override
    public int registrar(int idNodo, String titulo, String descripcion, String severidad, int idUsuario)
            throws SQLException {
        try (Connection con = ConexionBD.obtener();
             CallableStatement cs = con.prepareCall(SQL_REGISTRAR)) {
            cs.setInt(1, idNodo);
            cs.setString(2, titulo);
            cs.setString(3, descripcion);
            cs.setString(4, severidad);
            cs.setInt(5, idUsuario);
            try (ResultSet rs = cs.executeQuery()) {
                return rs.next() ? rs.getInt("IdTicket") : 0;
            }
        }
    }

    @Override
    public void cambiarEstado(int idTicket, String estado) throws SQLException {
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(SQL_CAMBIAR_ESTADO)) {
            ps.setString(1, estado);
            ps.setString(2, estado);
            ps.setInt(3, idTicket);
            ps.executeUpdate();
        }
    }

    private static LocalDateTime fecha(ResultSet rs, String columna) throws SQLException {
        Timestamp ts = rs.getTimestamp(columna);
        return ts == null ? null : ts.toLocalDateTime();
    }
}
