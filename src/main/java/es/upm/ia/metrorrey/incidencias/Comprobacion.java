package es.upm.ia.metrorrey.incidencias;

/* Comprobación que hace el personal de la estación sobre un reporte.
   El administrador la pide (PEDIDA) y el personal va a mirar. Si encuentra la incidencia queda
   COMPROBADA y el reporte pasa a confirmado. Si no la encuentra queda NO_ENCONTRADA y el
   administrador puede darlo por falso. Mientras se espera la respuesta el reporte sigue como estaba */
public enum Comprobacion {

    NINGUNA(""),
    PEDIDA("en comprobación por el personal de la estación"),
    COMPROBADA("el personal la ha comprobado"),
    NO_ENCONTRADA("el personal no la ha encontrado");

    private final String descripcion;

    Comprobacion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getDescripcion() {
        return descripcion;
    }

    // El personal ya ha respondido, la haya encontrado o no
    public boolean estaRespondida() {
        return this == COMPROBADA || this == NO_ENCONTRADA;
    }
}
