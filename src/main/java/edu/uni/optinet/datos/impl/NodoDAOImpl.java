package edu.uni.optinet.datos.impl;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

import edu.uni.optinet.datos.ConexionBD;
import edu.uni.optinet.datos.NodoDAO;
import edu.uni.optinet.modelo.Nodo;
import edu.uni.optinet.modelo.Region;

/**
 * Implementación JDBC de NodoDAO con PreparedStatement (Guía 06).
 */
public class NodoDAOImpl implements NodoDAO {

    private static final String SQL_LISTAR =
            "SELECT n.IdNodo, n.Codigo, n.Nombre, n.IdRegion, r.Nombre AS Region, n.TipoNodo, n.Tecnologia, "
            + "n.Latitud, n.Longitud, n.Altitud, n.AlturaTorre, n.TipoEnergia, n.Estado, n.FechaInstalacion "
            + "FROM dbo.Nodo n JOIN dbo.Region r ON r.IdRegion = n.IdRegion "
            + "WHERE n.Activo = 1 "
            + "AND (? IS NULL OR n.Codigo LIKE ? OR n.Nombre LIKE ?) "
            + "AND (? IS NULL OR n.IdRegion = ?) "
            + "AND (? IS NULL OR n.Tecnologia = ?) "
            + "ORDER BY n.Codigo";

    private static final String SQL_INSERTAR =
            "INSERT INTO dbo.Nodo (Codigo, Nombre, IdRegion, TipoNodo, Tecnologia, Latitud, Longitud, Altitud, "
            + "AlturaTorre, TipoEnergia, Estado, FechaInstalacion) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_ACTUALIZAR =
            "UPDATE dbo.Nodo SET Codigo = ?, Nombre = ?, IdRegion = ?, TipoNodo = ?, Tecnologia = ?, Latitud = ?, "
            + "Longitud = ?, Altitud = ?, AlturaTorre = ?, TipoEnergia = ?, Estado = ?, FechaInstalacion = ? "
            + "WHERE IdNodo = ?";

    /** Baja condicional: solo si el nodo está activo y no tiene OT abiertas (OPT-32). */
    private static final String SQL_BAJA =
            "UPDATE dbo.Nodo SET Activo = 0 WHERE IdNodo = ? AND Activo = 1 AND NOT EXISTS ("
            + "SELECT 1 FROM dbo.OrdenTrabajo WHERE IdNodo = ? AND Estado NOT IN (N'Cerrada', N'Cancelada'))";

    private static final String SQL_EXISTE_CODIGO =
            "SELECT COUNT(*) FROM dbo.Nodo WHERE Codigo = ? AND IdNodo <> ?";

    private static final String SQL_OT_ABIERTAS =
            "SELECT COUNT(*) FROM dbo.OrdenTrabajo WHERE IdNodo = ? AND Estado NOT IN (N'Cerrada', N'Cancelada')";

    private static final String SQL_REGIONES = "SELECT IdRegion, Nombre FROM dbo.Region ORDER BY Nombre";

    @Override
    public List<Nodo> listar(String texto, Integer idRegion, String tecnologia) throws SQLException {
        List<Nodo> lista = new ArrayList<>();
        String patron = (texto == null || texto.isBlank()) ? null : "%" + texto.trim() + "%";
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(SQL_LISTAR)) {
            ps.setString(1, patron);
            ps.setString(2, patron);
            ps.setString(3, patron);
            setEnteroONulo(ps, 4, idRegion);
            setEnteroONulo(ps, 5, idRegion);
            ps.setString(6, tecnologia);
            ps.setString(7, tecnologia);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
        }
        return lista;
    }

    @Override
    public void insertar(Nodo n) throws SQLException {
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(SQL_INSERTAR)) {
            asignarCampos(ps, n);
            ps.executeUpdate();
        }
    }

    @Override
    public void actualizar(Nodo n) throws SQLException {
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(SQL_ACTUALIZAR)) {
            asignarCampos(ps, n);
            ps.setInt(13, n.getIdNodo());
            ps.executeUpdate();
        }
    }

    @Override
    public boolean darDeBaja(int idNodo) throws SQLException {
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(SQL_BAJA)) {
            ps.setInt(1, idNodo);
            ps.setInt(2, idNodo);
            return ps.executeUpdate() == 1;
        }
    }

    @Override
    public boolean existeCodigo(String codigo, int idNodoExcluido) throws SQLException {
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(SQL_EXISTE_CODIGO)) {
            ps.setString(1, codigo);
            ps.setInt(2, idNodoExcluido);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    @Override
    public int contarOrdenesAbiertas(int idNodo) throws SQLException {
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(SQL_OT_ABIERTAS)) {
            ps.setInt(1, idNodo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    @Override
    public List<Region> listarRegiones() throws SQLException {
        List<Region> lista = new ArrayList<>();
        try (Connection con = ConexionBD.obtener();
             PreparedStatement ps = con.prepareStatement(SQL_REGIONES);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new Region(rs.getInt("IdRegion"), rs.getString("Nombre")));
            }
        }
        return lista;
    }

    private static void asignarCampos(PreparedStatement ps, Nodo n) throws SQLException {
        ps.setString(1, n.getCodigo());
        ps.setString(2, n.getNombre());
        ps.setInt(3, n.getIdRegion());
        ps.setString(4, n.getTipoNodo());
        ps.setString(5, n.getTecnologia());
        ps.setBigDecimal(6, n.getLatitud());
        ps.setBigDecimal(7, n.getLongitud());
        setDecimalONulo(ps, 8, n.getAltitud());
        setDecimalONulo(ps, 9, n.getAlturaTorre());
        ps.setString(10, n.getTipoEnergia());
        ps.setString(11, n.getEstado());
        if (n.getFechaInstalacion() == null) {
            ps.setNull(12, Types.DATE);
        } else {
            ps.setDate(12, Date.valueOf(n.getFechaInstalacion()));
        }
    }

    private static Nodo mapear(ResultSet rs) throws SQLException {
        Nodo n = new Nodo();
        n.setIdNodo(rs.getInt("IdNodo"));
        n.setCodigo(rs.getString("Codigo"));
        n.setNombre(rs.getString("Nombre"));
        n.setIdRegion(rs.getInt("IdRegion"));
        n.setRegion(rs.getString("Region"));
        n.setTipoNodo(rs.getString("TipoNodo"));
        n.setTecnologia(rs.getString("Tecnologia"));
        n.setLatitud(rs.getBigDecimal("Latitud"));
        n.setLongitud(rs.getBigDecimal("Longitud"));
        n.setAltitud(rs.getBigDecimal("Altitud"));
        n.setAlturaTorre(rs.getBigDecimal("AlturaTorre"));
        n.setTipoEnergia(rs.getString("TipoEnergia"));
        n.setEstado(rs.getString("Estado"));
        Date fecha = rs.getDate("FechaInstalacion");
        n.setFechaInstalacion(fecha == null ? null : fecha.toLocalDate());
        return n;
    }

    private static void setEnteroONulo(PreparedStatement ps, int i, Integer valor) throws SQLException {
        if (valor == null) {
            ps.setNull(i, Types.INTEGER);
        } else {
            ps.setInt(i, valor);
        }
    }

    private static void setDecimalONulo(PreparedStatement ps, int i, BigDecimal valor) throws SQLException {
        if (valor == null) {
            ps.setNull(i, Types.DECIMAL);
        } else {
            ps.setBigDecimal(i, valor);
        }
    }
}
