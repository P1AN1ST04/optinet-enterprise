package edu.uni.optinet.servicio;

import java.sql.SQLException;
import java.util.List;

import edu.uni.optinet.datos.OrdenTrabajoDAO;
import edu.uni.optinet.datos.RepuestoDAO;
import edu.uni.optinet.modelo.MovimientoInventario;
import edu.uni.optinet.modelo.OrdenTrabajo;
import edu.uni.optinet.modelo.Repuesto;
import edu.uni.optinet.modelo.Rol;
import edu.uni.optinet.modelo.Usuario;

/**
 * Reglas del inventario de repuestos (Módulo 4).
 * Regla principal: ningún repuesto sale del almacén sin una orden de trabajo abierta.
 */
public class InventarioService {

    private static final int MAX_POR_MOVIMIENTO = 1000;

    private final RepuestoDAO repuestoDAO;
    private final OrdenTrabajoDAO ordenTrabajoDAO;

    public InventarioService(RepuestoDAO repuestoDAO, OrdenTrabajoDAO ordenTrabajoDAO) {
        this.repuestoDAO = repuestoDAO;
        this.ordenTrabajoDAO = ordenTrabajoDAO;
    }

    public List<Repuesto> buscar(String texto, String familia) throws SQLException {
        return repuestoDAO.listar(texto, familia);
    }

    public List<MovimientoInventario> historial(Repuesto repuesto) throws SQLException {
        return repuesto == null ? List.of() : repuestoDAO.listarMovimientos(repuesto.getIdRepuesto(), 50);
    }

    /** OT abiertas a las que se puede despachar material. */
    public List<OrdenTrabajo> ordenesAbiertas() throws SQLException {
        return ordenTrabajoDAO.listar(null, true, null);
    }

    /** Solo el Jefe de Almacén y el Administrador registran movimientos. */
    public boolean puedeRegistrar(Usuario u) {
        return u != null && (u.getRol() == Rol.JEFE_ALMACEN || u.getRol() == Rol.ADMINISTRADOR);
    }

    public int registrarSalida(Repuesto repuesto, String cantidadTexto, OrdenTrabajo ot, String numeroSerie,
                               String numeroLote, String observacion, Usuario usuario)
            throws NegocioException, SQLException {
        validarPermiso(usuario);
        validarRepuesto(repuesto);
        int cantidad = leerCantidad(cantidadTexto);
        if (ot == null) {
            throw new NegocioException("Toda salida de repuesto requiere una orden de trabajo.");
        }
        if (!ot.estaAbierta()) {
            throw new NegocioException("La orden " + ot.getCodigo() + " no está abierta.");
        }
        if (cantidad > repuesto.getStockActual()) {
            throw new NegocioException("Stock insuficiente: hay " + repuesto.getStockActual() + " "
                    + repuesto.getUnidadMedida() + " de " + repuesto.getCodigoParte() + ".");
        }
        try {
            return repuestoDAO.registrarSalida(repuesto.getIdRepuesto(), cantidad, ot.getIdOT(),
                    usuario.getIdUsuario(), vacioANulo(numeroSerie), vacioANulo(numeroLote), vacioANulo(observacion));
        } catch (SQLException e) {
            throw NegocioException.desde(e);
        }
    }

    public int registrarEntrada(Repuesto repuesto, String cantidadTexto, String guiaRemision, String numeroLote,
                                String observacion, Usuario usuario) throws NegocioException, SQLException {
        validarPermiso(usuario);
        validarRepuesto(repuesto);
        int cantidad = leerCantidad(cantidadTexto);
        if (guiaRemision == null || guiaRemision.isBlank()) {
            throw new NegocioException("Ingrese el número de la guía de remisión.");
        }
        try {
            return repuestoDAO.registrarEntrada(repuesto.getIdRepuesto(), cantidad, usuario.getIdUsuario(),
                    guiaRemision.trim(), vacioANulo(numeroLote), vacioANulo(observacion));
        } catch (SQLException e) {
            throw NegocioException.desde(e);
        }
    }

    private void validarPermiso(Usuario u) throws NegocioException {
        if (!puedeRegistrar(u)) {
            throw new NegocioException("Solo el Jefe de Almacén o el Administrador registran movimientos.");
        }
    }

    private static void validarRepuesto(Repuesto r) throws NegocioException {
        if (r == null) {
            throw new NegocioException("Seleccione un repuesto de la tabla.");
        }
    }

    static int leerCantidad(String texto) throws NegocioException {
        int cantidad;
        try {
            cantidad = Integer.parseInt(texto == null ? "" : texto.trim());
        } catch (NumberFormatException e) {
            throw new NegocioException("La cantidad debe ser un número entero.");
        }
        if (cantidad <= 0 || cantidad > MAX_POR_MOVIMIENTO) {
            throw new NegocioException("La cantidad debe estar entre 1 y " + MAX_POR_MOVIMIENTO + ".");
        }
        return cantidad;
    }

    private static String vacioANulo(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
