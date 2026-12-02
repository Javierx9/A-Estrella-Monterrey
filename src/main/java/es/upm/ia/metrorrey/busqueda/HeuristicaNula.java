package es.upm.ia.metrorrey.busqueda;

import es.upm.ia.metrorrey.modelo.Estacion;
import es.upm.ia.metrorrey.modelo.Estado;

/*
 * Si h(n) = 0, la prioridad f(n) coincide con g(n) y se extrae primero el nodo con menor
 * coste acumulado, como en la búsqueda de coste uniforme. Sirve de referencia para
 * comparar el coste obtenido y los nodos expandidos con la heurística informada.
 */
public class HeuristicaNula implements Heuristica {

    @Override
    public double estimar(Estado n, Estacion meta) {
        return 0;
    }

    @Override
    public String getNombre() {
        return "h = 0 (coste uniforme)";
    }

    @Override
    public String toString() {
        return getNombre();
    }
}
