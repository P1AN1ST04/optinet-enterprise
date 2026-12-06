package edu.uni.optinet.servicio;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

import edu.uni.optinet.datos.NodoDAO;
import edu.uni.optinet.modelo.Nodo;
import edu.uni.optinet.modelo.Region;
import edu.uni.optinet.modelo.Rol;
import edu.uni.optinet.modelo.Usuario;

/**
 * Reglas de negocio de nodos / estaciones base (Módulo 2).
 */
public class NodoService {

    /** Formato de código: EB-XXX-000 (ej. EB-LIM-001). */
    private static final Pattern FORMATO_CODIGO = Pattern.compile("^EB-[A-Z]{3}-\\d{3}$");

    // Rango aproximado del territorio peruano
    private static final BigDecimal LAT_MIN = new BigDecimal("-18.5");
    private static final BigDecimal LAT_MAX = new BigDecimal("0.1");
    private static final BigDecimal LON_MIN = new BigDecimal("-81.5");
    private static final BigDecimal LON_MAX = new BigDecimal("-68.5");
    private static final BigDecimal ALTURA_MAX = new BigDecimal("150");

    private final NodoDAO nodoDAO;

    public NodoService(NodoDAO nodoDAO) {
        this.nodoDAO = nodoDAO;
    }

    public List<Nodo> buscar(String texto, Integer idRegion, String tecnologia) throws SQLException {
        return nodoDAO.listar(texto, idRegion, tecnologia);
    }

    public List<Region> listarRegiones() throws SQLException {
        return nodoDAO.listarRegiones();
    }

    /** Solo el Administrador y el Supervisor de Mantenimiento editan nodos; el NOC solo consulta. */
    public boolean puedeEditar(Usuario usuario) {
        return usuario != null
                && (usuario.getRol() == Rol.ADMINISTRADOR || usuario.getRol() == Rol.SUPERVISOR_MANTENIMIENTO);
    }

    /** Inserta si el nodo es nuevo (idNodo = 0) o actualiza si ya existe. */
    public void guardar(Nodo nodo, Usuario usuario) throws NegocioException, SQLException {
        if (!puedeEditar(usuario)) {
            throw new NegocioException("Su perfil no tiene permiso para modificar nodos.");
        }
        normalizar(nodo);
        validar(nodo);
        if (nodoDAO.existeCodigo(nodo.getCodigo(), nodo.getIdNodo())) {
            throw new NegocioException("Ya existe un nodo con el código " + nodo.getCodigo() + ".");
        }
        if (nodo.getIdNodo() == 0) {
            nodoDAO.insertar(nodo);
        } else {
            nodoDAO.actualizar(nodo);
        }
    }

    public void darDeBaja(Nodo nodo, Usuario usuario) throws NegocioException, SQLException {
        if (!puedeEditar(usuario)) {
            throw new NegocioException("Su perfil no tiene permiso para dar de baja nodos.");
        }
        if (nodo == null || nodo.getIdNodo() == 0) {
            throw new NegocioException("Seleccione un nodo.");
        }
        int abiertas = nodoDAO.contarOrdenesAbiertas(nodo.getIdNodo());
        if (abiertas > 0) {
            throw new NegocioException("No se puede dar de baja: el nodo tiene " + abiertas
                    + " orden(es) de trabajo abierta(s).");
        }
        // Segunda barrera: el UPDATE es condicional; si entre la consulta y la baja
        // se abrió una OT (u otro usuario ya dio de baja el nodo), no se aplica.
        if (!nodoDAO.darDeBaja(nodo.getIdNodo())) {
            throw new NegocioException("No se pudo dar de baja el nodo " + nodo.getCodigo()
                    + ": tiene órdenes de trabajo abiertas o ya fue dado de baja. Actualice la lista.");
        }
    }

    private static void normalizar(Nodo n) {
        if (n.getCodigo() != null) {
            n.setCodigo(n.getCodigo().trim().toUpperCase());
        }
        if (n.getNombre() != null) {
            n.setNombre(n.getNombre().trim());
        }
    }

    /** Valida los datos del formulario antes de enviarlos a la base de datos (Guía 06). */
    void validar(Nodo n) throws NegocioException {
        if (n.getCodigo() == null || n.getCodigo().isEmpty()) {
            throw new NegocioException("El código es obligatorio.");
        }
        if (!FORMATO_CODIGO.matcher(n.getCodigo()).matches()) {
            throw new NegocioException("El código debe tener el formato EB-XXX-000 (ej. EB-LIM-001).");
        }
        if (n.getNombre() == null || n.getNombre().isEmpty()) {
            throw new NegocioException("El nombre es obligatorio.");
        }
        if (n.getNombre().length() > 100) {
            throw new NegocioException("El nombre no puede superar los 100 caracteres.");
        }
        if (n.getIdRegion() <= 0) {
            throw new NegocioException("Seleccione la región.");
        }
        validarCatalogo(n.getTipoNodo(), Nodo.TIPOS, "el tipo de nodo");
        validarCatalogo(n.getTecnologia(), Nodo.TECNOLOGIAS, "la tecnología");
        validarCatalogo(n.getTipoEnergia(), Nodo.ENERGIAS, "el tipo de energía");
        validarCatalogo(n.getEstado(), Nodo.ESTADOS, "el estado operativo");
        if (n.getLatitud() == null || n.getLongitud() == null) {
            throw new NegocioException("La latitud y la longitud son obligatorias.");
        }
        if (n.getLatitud().compareTo(LAT_MIN) < 0 || n.getLatitud().compareTo(LAT_MAX) > 0
                || n.getLongitud().compareTo(LON_MIN) < 0 || n.getLongitud().compareTo(LON_MAX) > 0) {
            throw new NegocioException("Las coordenadas están fuera del territorio peruano.");
        }
        if (n.getAlturaTorre() != null
                && (n.getAlturaTorre().signum() <= 0 || n.getAlturaTorre().compareTo(ALTURA_MAX) > 0)) {
            throw new NegocioException("La altura de la torre debe estar entre 0 y 150 m.");
        }
        if (n.getFechaInstalacion() != null && n.getFechaInstalacion().isAfter(LocalDate.now())) {
            throw new NegocioException("La fecha de instalación no puede ser futura.");
        }
    }

    private static void validarCatalogo(String valor, String[] permitidos, String campo) throws NegocioException {
        if (valor == null || Arrays.stream(permitidos).noneMatch(valor::equals)) {
            throw new NegocioException("Seleccione " + campo + ".");
        }
    }
}
