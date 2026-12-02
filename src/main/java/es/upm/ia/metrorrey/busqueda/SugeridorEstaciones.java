package es.upm.ia.metrorrey.busqueda;

import es.upm.ia.metrorrey.modelo.Arista;
import es.upm.ia.metrorrey.modelo.Estacion;
import es.upm.ia.metrorrey.modelo.Estado;
import es.upm.ia.metrorrey.modelo.Geo;
import es.upm.ia.metrorrey.modelo.Red;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

/* Busca estaciones alternativas cuando el origen o el destino está bloqueado. */
final class SugeridorEstaciones {
    private final Red red;
    private final FuncionCoste coste;

    SugeridorEstaciones(Red red, FuncionCoste coste) {
        this.red = red;
        this.coste = coste;
    }

    /*
     * Conservamos cada extremo que se puede usar. Entre los pares utilizables conectados por
     * metro, elegimos el de menor suma de distancias en línea recta a las estaciones pedidas.
     * En empate se conserva el primero en el orden de recorrido de la red. La distancia
     * geográfica orienta la sugerencia. El modelo carece de datos de recorridos a pie.
     * Se admite la misma estación en ambos extremos, porque la salida ya cuenta como alcanzable.
     * Si no hay ningún par, las dos posiciones quedan a null.
     */
    Estacion[] buscar(Estacion origen, Estacion destino) {
        Estacion[] mejor = new Estacion[2];
        double minimo = Double.POSITIVE_INFINITY;
        for (Estacion salida : red.getEstaciones()) {
            if (candidata(salida, origen)) {
                Set<Estacion> alcanzables = alcanzables(salida);
                for (Estacion llegada : red.getEstaciones()) {
                    if (candidata(llegada, destino) && alcanzables.contains(llegada)) {
                        double distancia = Geo.distanciaMetros(origen, salida) + Geo.distanciaMetros(destino, llegada);
                        if (distancia < minimo) {
                            minimo = distancia;
                            mejor[0] = salida;
                            mejor[1] = llegada;
                        }
                    }
                }
            }
        }
        return mejor;
    }

    private boolean candidata(Estacion candidata, Estacion original) {
        return coste.esUtilizable(candidata) && (!coste.esUtilizable(original) || candidata.equals(original));
    }

    /*
     * Recorremos en anchura desde todas las líneas de la estación de salida. Solo seguimos
     * aristas utilizables según FuncionCoste. Basta con que se pueda llegar a una línea de
     * la estación de llegada para considerar conectado el par.
     */
    private Set<Estacion> alcanzables(Estacion salida) {
        Set<Estado> vistos = new HashSet<Estado>(red.getEstados(salida));
        ArrayDeque<Estado> pendientes = new ArrayDeque<Estado>(vistos);
        Set<Estacion> estaciones = new HashSet<Estacion>();
        while (!pendientes.isEmpty()) {
            Estado actual = pendientes.removeFirst();
            estaciones.add(actual.getEstacion());
            for (Arista arista : red.getSucesores(actual)) {
                if (!vistos.contains(arista.getDestino()) && !coste.coste(arista).esBloqueada()) {
                    vistos.add(arista.getDestino());
                    pendientes.addLast(arista.getDestino());
                }
            }
        }
        return estaciones;
    }
}
