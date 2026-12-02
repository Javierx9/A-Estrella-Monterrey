package es.upm.ia.metrorrey.busqueda;

import es.upm.ia.metrorrey.modelo.Estacion;
import es.upm.ia.metrorrey.modelo.Estado;

/**
 * Estima h(n), el coste que queda desde el estado n hasta la estación de destino.
 * Para esta implementación de A* debe devolver un valor finito, no negativo y en
 * segundos de coste, con h = 0 en todos los estados de la estación objetivo.
 * Como CERRADA no se reabre, exigimos consistencia con el contexto de búsqueda:
 * {@code h(n) <= c(n,m) + h(m)} para cada operador utilizable de n a m.
 */
public interface Heuristica {

    double estimar(Estado n, Estacion meta);

    String getNombre();
}
