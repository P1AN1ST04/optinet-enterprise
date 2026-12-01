package edu.uni.optinet.modelo;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Semáforo de cumplimiento de SLA de una OT o de un ticket.
 */
public enum EstadoSLA {

    EN_PLAZO("En plazo"),
    POR_VENCER("Por vencer"),
    VENCIDO("Vencido"),
    CUMPLIDO("Cumplido"),
    INCUMPLIDO("Fuera de SLA");

    private final String texto;

    EstadoSLA(String texto) {
        this.texto = texto;
    }

    public String getTexto() {
        return texto;
    }

    /**
     * Calcula el semáforo. "Por vencer" = queda el 25 % o menos del plazo.
     *
     * @param inicio  fecha de creación o apertura
     * @param limite  fecha límite del SLA
     * @param cierre  fecha de cierre (null si sigue abierto)
     * @param ahora   fecha actual
     */
    public static EstadoSLA calcular(LocalDateTime inicio, LocalDateTime limite, LocalDateTime cierre,
                                     LocalDateTime ahora) {
        if (limite == null) {
            return EN_PLAZO;
        }
        if (cierre != null) {
            return cierre.isAfter(limite) ? INCUMPLIDO : CUMPLIDO;
        }
        if (ahora.isAfter(limite)) {
            return VENCIDO;
        }
        long total = Duration.between(inicio == null ? ahora : inicio, limite).toMinutes();
        long restante = Duration.between(ahora, limite).toMinutes();
        return (total > 0 && restante * 4 <= total) ? POR_VENCER : EN_PLAZO;
    }

    @Override
    public String toString() {
        return texto;
    }
}
