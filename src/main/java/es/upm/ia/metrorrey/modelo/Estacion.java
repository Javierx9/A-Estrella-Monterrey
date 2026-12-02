package es.upm.ia.metrorrey.modelo;

/**
 * Estación física del metro.
 *
 * Igualdad: dos estaciones son iguales si tienen el mismo identificador,
 * aunque difieran el nombre o las coordenadas. El identificador es lo que define la estación en los
 * CSV, y {@link Red} no admite dos estaciones con el mismo identificador. Así una estación se puede
 * usar como clave de un {@code HashMap} y dentro de un {@code HashSet}.
 */
public class Estacion {

    private final String id;
    private final String nombre;
    private final double latitud;
    private final double longitud;
    private final boolean subterranea;
    private final boolean accesible;
    private final String posicionEtiqueta;

    /**
     * @param id   identificador único de los CSV (por ejemplo "felix_u_gomez"); no vacío
     * @param nombre    nombre que se muestra al usuario; no vacío
     * @param latitud    grados decimales
     * @param longitud   grados decimales
     * @param subterranea     si la estación está bajo tierra (no le afecta el clima)
     * @param accesible   si tiene acceso adaptado para movilidad reducida
     * @param posicionEtiqueta dónde se dibuja el nombre en el mapa (E, O, NE, NO, S, SO, VN, VS)
     * @throws IllegalArgumentException si faltan el id o el nombre, o las coordenadas no son válidas
     */
    public Estacion(String id, String nombre, double latitud, double longitud,
                    boolean subterranea, boolean accesible, String posicionEtiqueta) {
        if (id == null || id.isBlank() || nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("Una estación necesita identificador y nombre");
        }
        // Antes de guardar la estación comprobamos que sus coordenadas sean válidas.
        Geo.validarCoordenadas(latitud, longitud);
        this.id = id;
        this.nombre = nombre;
        this.latitud = latitud;
        this.longitud = longitud;
        this.subterranea = subterranea;
        this.accesible = accesible;
        this.posicionEtiqueta = posicionEtiqueta;
    }

    public String getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public double getLatitud() {
        return latitud;
    }

    public double getLongitud() {
        return longitud;
    }

    public boolean esSubterranea() {
        return subterranea;
    }

    public boolean esAccesible() {
        return accesible;
    }

    public String getPosicionEtiqueta() {
        return posicionEtiqueta;
    }

    // Para identificar una estación usamos su id, aunque cambie el nombre o la posición.
    @Override
    public boolean equals(Object otro) {
        boolean iguales;
        if (this == otro) {
            iguales = true;
        } else if (otro == null || getClass() != otro.getClass()) {
            iguales = false;
        } else {
            iguales = id.equals(((Estacion) otro).id);
        }
        return iguales;
    }

    // Usamos el mismo id que en equals para que funcione bien en mapas y conjuntos.
    @Override
    public int hashCode() {
        return id.hashCode();
    }

    // Cuando mostramos la estación, enseñamos su nombre y no el identificador del CSV.
    @Override
    public String toString() {
        return nombre;
    }
}
