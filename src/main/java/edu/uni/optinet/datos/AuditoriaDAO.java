package edu.uni.optinet.datos;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

import edu.uni.optinet.modelo.RegistroAuditoria;
import edu.uni.optinet.modelo.Usuario;

/**
 * Consultas de auditoría, indicadores y administración de cuentas.
 */
public interface AuditoriaDAO {

    /** Últimos registros de auditoría, opcionalmente de una tabla (null = todas). */
    List<RegistroAuditoria> listar(String tabla, int limite) throws SQLException;

    /** MTTR promedio en horas de las OT correctivas cerradas (vw_MTTRPorNodo). */
    BigDecimal mttrPromedioHoras() throws SQLException;

    List<Usuario> listarBloqueados() throws SQLException;

    /** Desbloquea la cuenta con sp_DesbloquearUsuario. */
    void desbloquear(int idUsuario) throws SQLException;
}
