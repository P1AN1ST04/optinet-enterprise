package edu.uni.optinet.datos;

import java.sql.SQLException;
import java.util.List;

import edu.uni.optinet.modelo.Ticket;

/**
 * Acceso a datos de tickets del NOC.
 */
public interface TicketDAO {

    /** Tickets filtrados por severidad (null = todas); opcionalmente solo los abiertos. */
    List<Ticket> listar(String severidad, boolean soloAbiertos) throws SQLException;

    /** Registra el ticket con sp_RegistrarTicket (calcula el vencimiento SLA). Devuelve su Id. */
    int registrar(int idNodo, String titulo, String descripcion, String severidad, int idUsuario) throws SQLException;

    /** Cambia el estado; si es Resuelto o Cerrado registra la fecha de cierre. */
    void cambiarEstado(int idTicket, String estado) throws SQLException;
}
