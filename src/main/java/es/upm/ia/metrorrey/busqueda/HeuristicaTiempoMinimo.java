package es.upm.ia.metrorrey.busqueda;

import es.upm.ia.metrorrey.modelo.Estacion;
import es.upm.ia.metrorrey.modelo.Estado;
import es.upm.ia.metrorrey.modelo.Geo;

/*
 * h(n) estima en segundos el coste que falta hasta la estación objetivo. Usamos la distancia
 * de Haversine (en metros), el arco más corto entre las estaciones sobre una esfera.
 * La distancia que recorre el tren por la vía puede ser mayor. Dividimos esa distancia por
 * v_max (en m/s), el mayor cociente distancia geográfica / tiempo base de los tramos de la red.
 *
 * Para cada tramo n → m, por cómo se obtiene v_max, d(n,m) / v_max <= tiempo base del tramo.
 * Los extras de clima, incidencias y preferencias son no negativos, así que el tiempo base
 * queda por debajo o igual al coste c(n,m) de un tramo utilizable. Por la desigualdad triangular,
 * d(n,M) <= d(n,m) + d(m,M). Al dividir por v_max resulta h(n) <= c(n,m) + h(m).
 * En un transbordo los estados comparten estación, por lo que h(n) = h(m), y el coste del
 * transbordo es no negativo. Las conexiones bloqueadas quedan fuera de la comprobación.
 *
 * Esto da consistencia. Como h(M) = 0, sumar la desigualdad a lo largo de cualquier camino
 * hasta la meta da h(n) <= coste de ese camino. Por tanto h es minorante (admisible).
 * Con costes no negativos y una h consistente que vale cero en la meta, A* puede cerrar
 * cada estado en su primera extracción válida. En aritmética exacta, si se acepta toda
 * mejora de g, la primera meta extraída tiene el coste mínimo del modelo para los tiempos
 * estimados y las preferencias del viaje. AEstrella descarta mejoras de hasta EPSILON
 * segundos de coste, de modo que la garantía exacta no se traslada directamente al código.
 */
public class HeuristicaTiempoMinimo implements Heuristica {

    private final double velocidadMaximaMs;

    /**
     * El constructor comprueba que la velocidad sea finita y positiva. Quien llama debe
     * proporcionar un valor que acote las velocidades deducidas de los tramos.
     *
     * @param velocidadMaximaMs máxima velocidad deducida de los tramos de la red o una cota
     *                          superior, en metros por segundo
     * @throws IllegalArgumentException si la velocidad no es finita o no es positiva
     */
    public HeuristicaTiempoMinimo(double velocidadMaximaMs) {
        if (!Double.isFinite(velocidadMaximaMs) || velocidadMaximaMs <= 0) {
            throw new IllegalArgumentException("La velocidad máxima debe ser finita y positiva");
        }
        this.velocidadMaximaMs = velocidadMaximaMs;
    }

    @Override
    public double estimar(Estado n, Estacion meta) {
        return Geo.distanciaMetros(n.getEstacion(), meta) / velocidadMaximaMs;
    }

    @Override
    public String getNombre() {
        return "Distancia en línea recta / v_max";
    }

    @Override
    public String toString() {
        return "Línea recta / v_max (A*)";
    }
}
