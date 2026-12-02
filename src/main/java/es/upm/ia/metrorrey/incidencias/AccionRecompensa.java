package es.upm.ia.metrorrey.incidencias;

/* Acciones de un usuario que suman o restan puntos y cuándo se aplican.
   Nunca se dan puntos antes de tiempo: un reporte nuevo no cuenta hasta que se confirma, los de una
   incidencia arreglada se dan una sola vez y un reporte falso solo resta cuando se comprueba que lo es */
public enum AccionRecompensa {

    REPORTE_CONFIRMADO("Reportar una incidencia real por primera vez",
            "Cuando la confirman otros 2 usuarios (1 si eres fiable) o el personal de la estación al comprobarla. "
                    + "Los reportes nuevos no se confirman automáticamente.", 10),
    CONFIRMAR_QUE_SIGUE("Confirmar que una incidencia ya reportada sigue ahí",
            "Cuando la incidencia queda confirmada. Reportar una que ya está abierta cuenta como confirmación.", 5),
    ARREGLADA_GRACIAS_AL_REPORTE("Incidencia arreglada por el personal del metro gracias a tu reporte",
            "Cuando, ya comprobada y arreglada, el administrador la da por resuelta. Una sola vez por incidencia.", 3),
    REPORTE_FALSO("Reporte falso",
            "Solo cuando el personal no la encuentra y el administrador la da por falsa, no porque otro "
                    + "usuario lo contradiga.", -15);

    private final String accion;
    private final String condicion;
    private final int puntos;

    AccionRecompensa(String accion, String condicion, int puntos) {
        this.accion = accion;
        this.condicion = condicion;
        this.puntos = puntos;
    }

    public String getAccion() {
        return accion;
    }

    // Explica cuándo se dan o se quitan los puntos
    public String getCondicion() {
        return condicion;
    }

    public int getPuntos() {
        return puntos;
    }

    // Puntos con su signo delante para enseñarlos en pantalla
    public String getPuntosConSigno() {
        String texto;
        if (puntos >= 0) {
            texto = "+" + puntos;
        } else {
            texto = "−" + (-puntos);
        }
        return texto;
    }
}
