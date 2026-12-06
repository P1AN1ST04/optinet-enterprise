package edu.uni.optinet.servicio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormatSymbols;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import edu.uni.optinet.datos.ReporteDAO;
import edu.uni.optinet.modelo.DatosConfiabilidad;
import edu.uni.optinet.modelo.IndicadorNodo;
import edu.uni.optinet.modelo.ReporteConfiabilidad;
import edu.uni.optinet.modelo.Rol;
import edu.uni.optinet.modelo.Usuario;

/**
 * Reportes de mantenimiento del Módulo 6: MTTR, MTBF y disponibilidad por nodo.
 *
 * Para cada nodo en el periodo P (en minutos):
 *   tiempo fuera F = minutos con una OT correctiva abierta (máximo P)
 *   MTTR = minutos de reparación de las correctivas cerradas / número de cerradas
 *   MTBF = (P - F) / número de fallas
 *   disponibilidad = (P - F) / P × 100
 * Los totales de la red se calculan con las sumas de todos los nodos.
 */
public class ReporteService {

    /** Meta de disponibilidad del objetivo general del proyecto (sección 5). */
    public static final BigDecimal META_DISPONIBILIDAD = new BigDecimal("99.85");
    public static final int MAX_DIAS = 366;

    private static final BigDecimal SESENTA = BigDecimal.valueOf(60);
    private static final BigDecimal CIEN = BigDecimal.valueOf(100);

    private final ReporteDAO dao;
    private final Clock reloj;

    public ReporteService(ReporteDAO dao) {
        this(dao, Clock.systemDefaultZone());
    }

    /** Constructor con reloj inyectable, para las pruebas. */
    public ReporteService(ReporteDAO dao, Clock reloj) {
        this.dao = dao;
        this.reloj = reloj;
    }

    public boolean puedeVer(Usuario u) {
        return u != null && Arrays.asList(Rol.ADMINISTRADOR, Rol.SUPERVISOR_MANTENIMIENTO, Rol.INGENIERO_NOC)
                .contains(u.getRol());
    }

    /** Periodo por defecto: los últimos 90 días hasta hoy. */
    public LocalDate[] periodoPorDefecto() {
        LocalDate hoy = LocalDate.now(reloj);
        return new LocalDate[] { hoy.minusDays(89), hoy };
    }

    /**
     * Genera el reporte del periodo [desde, hasta] (ambos días incluidos).
     * Si el periodo llega a hoy, se corta en la hora actual.
     */
    public ReporteConfiabilidad generar(LocalDate desde, LocalDate hasta, Usuario usuario)
            throws NegocioException, SQLException {
        if (!puedeVer(usuario)) {
            throw new NegocioException("Su perfil no puede ver los reportes de mantenimiento.");
        }
        validarPeriodo(desde, hasta);

        LocalDateTime inicio = desde.atStartOfDay();
        LocalDateTime ahora = LocalDateTime.now(reloj);
        LocalDateTime finDia = hasta.plusDays(1).atStartOfDay();
        LocalDateTime fin = finDia.isAfter(ahora) ? ahora : finDia;
        long periodo = Duration.between(inicio, fin).toMinutes();
        if (periodo <= 0) {
            throw new NegocioException("El periodo seleccionado todavía no tiene horas transcurridas.");
        }

        List<DatosConfiabilidad> datos = dao.datosConfiabilidad(inicio, fin);
        List<IndicadorNodo> nodos = new ArrayList<>(datos.size());
        int fallas = 0, reparadas = 0;
        long minReparacion = 0, minFuera = 0;
        for (DatosConfiabilidad d : datos) {
            nodos.add(indicador(d, periodo));
            fallas += d.fallas();
            reparadas += d.reparadas();
            minReparacion += d.minutosReparacion();
            minFuera += Math.min(Math.max(d.minutosFuera(), 0), periodo);
        }
        nodos.sort(Comparator.comparing(IndicadorNodo::disponibilidad)
                .thenComparing(IndicadorNodo::fallas, Comparator.reverseOrder())
                .thenComparing(IndicadorNodo::codigo));

        long total = periodo * datos.size();
        BigDecimal disponibilidad = total == 0 ? null : porcentaje(total - minFuera, total);
        long bajoMeta = nodos.stream().filter(n -> !n.cumpleMeta()).count();
        return new ReporteConfiabilidad(desde, hasta, List.copyOf(nodos), fallas,
                horas(minReparacion, reparadas), horas(total - minFuera, fallas), disponibilidad, bajoMeta);
    }

    static IndicadorNodo indicador(DatosConfiabilidad d, long periodo) {
        long fuera = Math.min(Math.max(d.minutosFuera(), 0), periodo);
        long operativo = periodo - fuera;
        BigDecimal disponibilidad = porcentaje(operativo, periodo);
        return new IndicadorNodo(d.codigo(), d.nombre(), d.region(), d.fallas(),
                horas(d.minutosReparacion(), d.reparadas()), horas(operativo, d.fallas()),
                disponibilidad, disponibilidad.compareTo(META_DISPONIBILIDAD) >= 0);
    }

    /**
     * Exporta el reporte en CSV separado por punto y coma, que Excel abre directamente.
     * Los decimales usan el separador de la configuración regional del equipo, para que
     * Excel los lea como números (por ejemplo, punto en es-PE y coma en es-ES).
     */
    public String aCsv(ReporteConfiabilidad r) {
        return aCsv(r, Locale.getDefault(Locale.Category.FORMAT));
    }

    /** Exporta el reporte en CSV con el separador decimal de la configuración regional indicada. */
    public String aCsv(ReporteConfiabilidad r, Locale locale) {
        char dec = DecimalFormatSymbols.getInstance(locale).getDecimalSeparator();
        StringBuilder sb = new StringBuilder();
        sb.append("Reporte de confiabilidad OptiNet Enterprise;").append(r.desde()).append(" a ").append(r.hasta()).append('\n');
        sb.append("Red;;;").append(r.totalFallas()).append(';').append(num(r.mttrHoras(), dec)).append(';')
          .append(num(r.mtbfHoras(), dec)).append(';').append(num(r.disponibilidad(), dec)).append(';')
          .append(r.nodosBajoMeta()).append(" nodos bajo la meta\n");
        sb.append("Código;Nodo;Región;Fallas;MTTR (h);MTBF (h);Disponibilidad (%);Cumple meta ")
          .append(num(META_DISPONIBILIDAD, dec)).append(" %\n");
        for (IndicadorNodo n : r.nodos()) {
            sb.append(campo(n.codigo())).append(';').append(campo(n.nombre())).append(';').append(campo(n.region())).append(';')
              .append(n.fallas()).append(';').append(num(n.mttrHoras(), dec)).append(';').append(num(n.mtbfHoras(), dec)).append(';')
              .append(num(n.disponibilidad(), dec)).append(';').append(n.cumpleMeta() ? "Sí" : "No").append('\n');
        }
        return sb.toString();
    }

    private static void validarPeriodo(LocalDate desde, LocalDate hasta) throws NegocioException {
        if (desde == null || hasta == null) {
            throw new NegocioException("Seleccione la fecha inicial y la fecha final del periodo.");
        }
        if (desde.isAfter(hasta)) {
            throw new NegocioException("La fecha inicial no puede ser posterior a la fecha final.");
        }
        if (ChronoUnit.DAYS.between(desde, hasta) + 1 > MAX_DIAS) {
            throw new NegocioException("El periodo no puede superar un año.");
        }
    }

    private static BigDecimal horas(long minutos, long cantidad) {
        if (cantidad <= 0) {
            return null;
        }
        return BigDecimal.valueOf(minutos).divide(SESENTA.multiply(BigDecimal.valueOf(cantidad)), 2, RoundingMode.HALF_UP);
    }

    private static BigDecimal porcentaje(long parte, long total) {
        return BigDecimal.valueOf(parte).multiply(CIEN).divide(BigDecimal.valueOf(total), 3, RoundingMode.HALF_UP);
    }

    private static String num(BigDecimal v, char dec) {
        return v == null ? "" : v.toPlainString().replace('.', dec);
    }

    private static String campo(String texto) {
        if (texto == null) {
            return "";
        }
        if (texto.contains(";") || texto.contains("\"") || texto.contains("\n")) {
            return '"' + texto.replace("\"", "\"\"") + '"';
        }
        return texto;
    }
}
