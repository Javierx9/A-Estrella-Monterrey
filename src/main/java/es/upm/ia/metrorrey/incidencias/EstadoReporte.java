package es.upm.ia.metrorrey.incidencias;

/* Un reporte pasa por diferentes estados desde que es notificado hasta que es resuelto.
Para controlarlos, manejamos este enum en funcion de la situacion que atraviese.
Como estados pondremos 4, con los que consideramos que es suficiente para llevar a cabo el control
de reportes */
public enum EstadoReporte {

    PENDIENTE("Pendiente"),
    CONFIRMADA("Confirmada"),
    RESUELTA("Resuelta"),
    FALSA("Falsa");

    private final String etiqueta;

    EstadoReporte(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    // No se ha confirmado ni denegado la incidencia
    public boolean estaAbierta() {
        return this == PENDIENTE || this == CONFIRMADA;
    }

    // Si la incidencia se ha comprobado o resuelto es que era real
    public boolean esReal() {
        return this == CONFIRMADA || this == RESUELTA;
    }
}
