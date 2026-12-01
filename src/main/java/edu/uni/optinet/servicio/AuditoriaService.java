package edu.uni.optinet.servicio;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

import edu.uni.optinet.datos.AuditoriaDAO;
import edu.uni.optinet.modelo.RegistroAuditoria;
import edu.uni.optinet.modelo.Rol;
import edu.uni.optinet.modelo.Usuario;

/**
 * Auditoría, indicadores y desbloqueo de cuentas (Módulo 6). Solo Administrador.
 */
public class AuditoriaService {

    public static final String[] TABLAS = { "Nodo", "OrdenTrabajo", "Repuesto", "Ticket" };
    private static final int LIMITE = 300;

    private final AuditoriaDAO dao;

    public AuditoriaService(AuditoriaDAO dao) {
        this.dao = dao;
    }

    public List<RegistroAuditoria> listar(String tabla, Usuario usuario) throws NegocioException, SQLException {
        validarAdmin(usuario);
        return dao.listar(tabla, LIMITE);
    }

    public BigDecimal mttrPromedioHoras() throws SQLException {
        return dao.mttrPromedioHoras();
    }

    public List<Usuario> listarBloqueados(Usuario usuario) throws NegocioException, SQLException {
        validarAdmin(usuario);
        return dao.listarBloqueados();
    }

    public void desbloquear(Usuario bloqueado, Usuario usuario) throws NegocioException, SQLException {
        validarAdmin(usuario);
        if (bloqueado == null) {
            throw new NegocioException("Seleccione un usuario bloqueado.");
        }
        try {
            dao.desbloquear(bloqueado.getIdUsuario());
        } catch (SQLException e) {
            throw NegocioException.desde(e);
        }
    }

    private static void validarAdmin(Usuario u) throws NegocioException {
        if (u == null || u.getRol() != Rol.ADMINISTRADOR) {
            throw new NegocioException("Solo el Administrador puede ver la auditoría.");
        }
    }
}
