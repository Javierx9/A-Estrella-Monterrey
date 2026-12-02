package es.upm.ia.metrorrey.incidencias;

// Tipos de incidencia y su efecto sobre la búsqueda
public enum TipoIncidencia {

    RETRASO_TRAMO("Retraso en un tramo", true, true, false,
            "Los trenes tardan más entre dos estaciones consecutivas"),
    TRAMO_CORTADO("Tramo cortado", true, false, true,
            "No circulan trenes entre dos estaciones consecutivas"),
    ESTACION_CERRADA("Estación cerrada", false, false, true,
            "Los trenes pasan sin parar:no se puede subir, bajar ni hacer transbordo"),
    ASCENSOR_AVERIADO("Ascensor averiado", false, false, true,
            "La estacion deja de ser accesible para personas con movilidad reducida"),
    ESCALERA_AVERIADA("Escalera mecánica averiada", false, true, false,
            "Los transbordos en la estación tardan mas");

    private final String etiqueta;
    private final boolean deTramo;
    private final boolean usaSegundos;
    private final boolean bloquea;
    private final String descripcion;

    TipoIncidencia(String etiqueta, boolean deTramo, boolean usaSegundos, boolean bloquea, String descripcion) {
        this.etiqueta = etiqueta;
        this.deTramo = deTramo;
        this.usaSegundos = usaSegundos;
        this.bloquea = bloquea;
        this.descripcion = descripcion;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    // Devuelve true si afecra a un tramo y false si afecta a una estacion
    public boolean esDeTramo() {
        return deTramo;
    }

    // Devuelve true si añade tiempo
    public boolean usaSegundos() {
        return usaSegundos;
    }

    // Devuelve true si hay que impedir que se use algo
    public boolean bloquea() {
        return bloquea;
    }

    // Texto de ayuda del diálogo y del panel de incidencias
    public String getDescripcion() {
        return descripcion;
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
