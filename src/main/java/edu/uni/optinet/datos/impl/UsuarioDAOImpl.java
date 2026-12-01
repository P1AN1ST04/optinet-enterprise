package edu.uni.optinet.datos.impl;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

import edu.uni.optinet.datos.ConexionBD;
import edu.uni.optinet.datos.UsuarioDAO;
import edu.uni.optinet.modelo.EstadoCuenta;
import edu.uni.optinet.modelo.Rol;
import edu.uni.optinet.modelo.Usuario;

/**
 * Implementación JDBC de UsuarioDAO. Todas las consultas usan
 * PreparedStatement / CallableStatement con parámetros (Guía 05).
 */
public class UsuarioDAOImpl implements UsuarioDAO {

    private static final String SQL_BUSCAR =
            "SELECT u.IdUsuario, u.NombreUsuario, u.PasswordHash, u.NombreCompleto, u.Email, "
            + "r.Nombre AS Rol, u.IdCuadrilla, u.IntentosFallidos, u.Bloqueado, u.Activo "
            + "FROM dbo.Usuario u JOIN dbo.Rol r ON r.IdRol = u.IdRol "
            + "WHERE u.NombreUsuario = ?";

    private static final String SQL_REGISTRAR_INTENTO = "{call dbo.sp_RegistrarIntentoLogin(?, ?, ?)}";

    @Override
    public Optional<Usuario> buscarPorNombreUsuario(String nombreUsuario) throws SQLException {
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(SQL_BUSCAR)) {
            ps.setString(1, nombreUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Usuario u = new Usuario();
                u.setIdUsuario(rs.getInt("IdUsuario"));
                u.setNombreUsuario(rs.getString("NombreUsuario"));
                u.setPasswordHash(rs.getString("PasswordHash"));
                u.setNombreCompleto(rs.getString("NombreCompleto"));
                u.setEmail(rs.getString("Email"));
                u.setRol(Rol.desdeNombre(rs.getString("Rol")));
                int idCuadrilla = rs.getInt("IdCuadrilla");
                u.setIdCuadrilla(rs.wasNull() ? null : idCuadrilla);
                u.setIntentosFallidos(rs.getInt("IntentosFallidos"));
                u.setBloqueado(rs.getBoolean("Bloqueado"));
                u.setActivo(rs.getBoolean("Activo"));
                return Optional.of(u);
            }
        }
    }

    @Override
    public EstadoCuenta registrarIntento(String nombreUsuario, boolean exitoso, String equipoCliente)
            throws SQLException {
        try (Connection con = ConexionBD.obtener();
             CallableStatement cs = con.prepareCall(SQL_REGISTRAR_INTENTO)) {
            cs.setString(1, nombreUsuario);
            cs.setBoolean(2, exitoso);
            cs.setString(3, equipoCliente);
            try (ResultSet rs = cs.executeQuery()) {
                if (rs.next()) {
                    return new EstadoCuenta(rs.getInt("IntentosFallidos"), rs.getBoolean("Bloqueado"));
                }
            }
        }
        return new EstadoCuenta(0, false);
    }
}
