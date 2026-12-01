package edu.uni.optinet.datos.impl;

import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import edu.uni.optinet.datos.AuditoriaDAO;
import edu.uni.optinet.datos.ConexionBD;
import edu.uni.optinet.modelo.RegistroAuditoria;
import edu.uni.optinet.modelo.Rol;
import edu.uni.optinet.modelo.Usuario;

/**
 * Implementación JDBC de AuditoriaDAO.
 */
public class AuditoriaDAOImpl implements AuditoriaDAO {

    private static final String SQL_LISTAR =
            "SELECT TOP (?) Fecha, Tabla, Operacion, IdRegistro, UsuarioApp, UsuarioBD, ValoresAnteriores, ValoresNuevos "
            + "FROM dbo.Auditoria WHERE (? IS NULL OR Tabla = ?) ORDER BY Fecha DESC, IdAuditoria DESC";

    private static final String SQL_MTTR =
            "SELECT CAST(SUM(MTTRHoras * OTCorrectivasCerradas) / NULLIF(SUM(OTCorrectivasCerradas), 0) AS DECIMAL(10,2)) "
            + "FROM dbo.vw_MTTRPorNodo";

    private static final String SQL_BLOQUEADOS =
            "SELECT u.IdUsuario, u.NombreUsuario, u.NombreCompleto, r.Nombre AS Rol FROM dbo.Usuario u "
            + "JOIN dbo.Rol r ON r.IdRol = u.IdRol WHERE u.Bloqueado = 1 ORDER BY u.NombreUsuario";

    private static final String SQL_DESBLOQUEAR = "{call dbo.sp_DesbloquearUsuario(?)}";

    @Override
    public List<RegistroAuditoria> listar(String tabla, int limite) throws SQLException {
        List<RegistroAuditoria> lista = new ArrayList<>();
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(SQL_LISTAR)) {
            ps.setInt(1, limite);
            ps.setString(2, tabla);
            ps.setString(3, tabla);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp fecha = rs.getTimestamp("Fecha");
                    lista.add(new RegistroAuditoria(
                            fecha == null ? null : fecha.toLocalDateTime(),
                            rs.getString("Tabla"),
                            rs.getString("Operacion"),
                            rs.getString("IdRegistro"),
                            rs.getString("UsuarioApp"),
                            rs.getString("UsuarioBD"),
                            rs.getString("ValoresAnteriores"),
                            rs.getString("ValoresNuevos")));
                }
            }
        }
        return lista;
    }

    @Override
    public BigDecimal mttrPromedioHoras() throws SQLException {
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(SQL_MTTR);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getBigDecimal(1) : null;
        }
    }

    @Override
    public List<Usuario> listarBloqueados() throws SQLException {
        List<Usuario> lista = new ArrayList<>();
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(SQL_BLOQUEADOS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Usuario u = new Usuario(rs.getInt("IdUsuario"), rs.getString("NombreUsuario"),
                        rs.getString("NombreCompleto"), Rol.desdeNombre(rs.getString("Rol")));
                u.setBloqueado(true);
                lista.add(u);
            }
        }
        return lista;
    }

    @Override
    public void desbloquear(int idUsuario) throws SQLException {
        try (Connection con = ConexionBD.obtener();
             CallableStatement cs = con.prepareCall(SQL_DESBLOQUEAR)) {
            cs.setInt(1, idUsuario);
            cs.execute();
        }
    }
}
