package es.upm.ia.metrorrey.modelo;

/**
 * Arista dirigida del grafo: un tramo o un transbordo.
 *
 * Igualdad: no se redefine {@code equals}, así que cada arista es un objeto
 * distinto. Las aristas las crea una sola vez {@link Red} y nunca se usan como clave ni se comparan;
 * para saber si dos tramos son el mismo se comparan sus estados (ver {@code Incidencia.afectaTramo}).
 */
public class Arista {

    private final Estado origen;
    private final Estado destino;
    private final boolean transbordo;
    private final int segundos;
    private final int segundosMovilidadReducida;
    private final boolean accesible;

    /**
     * @param origen       estado de salida
     * @param destino      estado de llegada
     * @param transbordo       true si es un transbordo, false si es un tramo
     * @param segundos      tiempo de los datos
     * @param segundosMovilidadReducida tiempo con movilidad reducida (en los tramos, el mismo)
     * @param accesible       si se puede recorrer con movilidad reducida
     */
    public Arista(Estado origen, Estado destino, boolean transbordo, int segundos,
                  int segundosMovilidadReducida, boolean accesible) {
        // Antes de crear la conexión comprobamos que tenga origen, destino y tiempos válidos.
        if (origen == null || destino == null) {
            throw new IllegalArgumentException("Una arista necesita origen y destino");
        }
        if (segundos <= 0 || segundosMovilidadReducida <= 0) {
            throw new IllegalArgumentException("Los tiempos de una arista deben ser positivos");
        }
        this.origen = origen;
        this.destino = destino;
        this.transbordo = transbordo;
        this.segundos = segundos;
        this.segundosMovilidadReducida = segundosMovilidadReducida;
        this.accesible = accesible;
    }

    //Crea un tramo. Los tramos siempre son accesibles: quien va en el tren no necesita ascensor. 
	
    // En los tramos seguimos dentro del tren, así que no necesitamos un tiempo adaptado.
    public static Arista crearTramo(Estado origen, Estado destino, int segundos) {
        return new Arista(origen, destino, false, segundos, segundos, true);
    }

    // Para los transbordos guardamos por separado el tiempo normal y el adaptado.
    public static Arista crearTransbordo(Estado origen, Estado destino, int segundos,
                                         int segundosMovilidadReducida, boolean accesible) {
        return new Arista(origen, destino, true, segundos, segundosMovilidadReducida, accesible);
    }

    public Estado getOrigen() {
        return origen;
    }

    public Estado getDestino() {
        return destino;
    }

    public boolean esTransbordo() {
        return transbordo;
    }

    public int getSegundos() {
        return segundos;
    }

    public int getSegundosMovilidadReducida() {
        return segundosMovilidadReducida;
    }

    public boolean esAccesible() {
        return accesible;
    }

    // La misma arista recorrida en sentido contrario. 
	
    // Creamos la conexión en sentido contrario, manteniendo sus tiempos y condiciones.
    public Arista inversa() {
        return new Arista(destino, origen, transbordo, segundos, segundosMovilidadReducida, accesible);
    }

    // Así podemos identificar fácilmente la conexión cuando se muestra por pantalla.
    @Override
    public String toString() {
        return origen + " -> " + destino;
    }
}

