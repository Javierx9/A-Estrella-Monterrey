package es.upm.ia.metrorrey.modelo;

/**
 * Nodo del espacio de búsqueda: una estación junto con la línea en la que se está.
 *
 * Se necesita la línea para saber cuándo hay transbordo: Cuauhtémoc-L1 y Cuauhtémoc-L2
 * son estados distintos unidos por una arista de transbordo.
 *
 * {@code equals} y {@code hashCode} dependen solo de la estación y la línea, para que el
 * estado funcione como clave de un {@code HashMap} y dentro de un {@code HashSet} (lista CERRADA).
 * Por eso g, h y el padre NO están aquí: pertenecen al nodo de búsqueda, no al estado.
 */
public class Estado {

    private final Estacion estacion;
    private final Linea linea;

    public Estado(Estacion estacion, Linea linea) {
        // Comprobamos que el estado tenga una estación y una línea antes de crearlo.
        if (estacion == null || linea == null) {
            throw new IllegalArgumentException("Un estado necesita estación y línea");
        }
        this.estacion = estacion;
        this.linea = linea;
    }

    public Estacion getEstacion() {
        return estacion;
    }

    public Linea getLinea() {
        return linea;
    }

    // Dos estados son iguales solo si coinciden la estación y la línea.
    @Override
    public boolean equals(Object otro) {
        boolean iguales;
        if (this == otro) {
            iguales = true;
        } else if (otro == null || getClass() != otro.getClass()) {
            iguales = false;
        } else {
            Estado e = (Estado) otro;
            iguales = estacion.equals(e.estacion) && linea == e.linea;
        }
        return iguales;
    }

    // Calculamos el hash con esos mismos dos datos para que coincida con equals.
    @Override
    public int hashCode() {
        return 31 * estacion.hashCode() + linea.hashCode();
    }

    // Mostramos también la línea para distinguir los estados de una estación de transbordo.
    @Override
    public String toString() {
        return estacion.getNombre() + " (" + linea.name() + ")";
    }
}
