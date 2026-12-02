package es.upm.ia.metrorrey.busqueda;

import es.upm.ia.metrorrey.modelo.Arista;
import es.upm.ia.metrorrey.modelo.Estacion;
import es.upm.ia.metrorrey.modelo.Estado;
import es.upm.ia.metrorrey.modelo.Red;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/*
 * A* sobre el grafo del metro. Cada estado reúne una estación y una línea. Los operadores
 * son recorrer un tramo de esa línea o cambiar de línea en la misma estación. FuncionCoste
 * decide qué operadores se pueden aplicar y cuánto cuesta cada uno en este viaje.
 *
 * ABIERTA guarda los nodos pendientes en una PriorityQueue, que permite extraer el de menor
 * f(n) = g(n) + h(n) sin ordenar toda la lista en cada iteración. NodoBusqueda resuelve los
 * empates por h(n) y por el texto del estado. CERRADA guarda los estados ya procesados.
 *
 * La cola no ofrece una operación para actualizar la prioridad de una entrada. Si mejora
 * el camino a un estado pendiente, encolamos un nodo con la nueva g y su nuevo padre.
 * La entrada anterior se descarta si llega a salir de la cola.
 */
public class AEstrella {

    private static final double EPSILON = 1e-9;

    private final Red red;

    public AEstrella(Red red) {
        if (red == null) {
            throw new IllegalArgumentException("La búsqueda necesita una red");
        }
        this.red = red;
    }

    /**
     * Busca la ruta de menor coste.
     *
     * <p>Origen y destino deben ser los objetos registrados en la red. La heurística debe cumplir
     * el contrato de {@link Heuristica}. Con costes no negativos, h consistente y h = 0 en los
     * estados objetivo, el A* sin reaperturas obtiene el coste mínimo en aritmética exacta si
     * acepta toda mejora de g. Esta implementación ignora mejoras de hasta EPSILON segundos de
     * coste. El criterio de optimalidad se refiere al coste del modelo para este contexto.
     *
     * @param origen     estación de salida
     * @param destino    estación de llegada
     * @param contexto   circunstancias del viaje (accesibilidad, clima, incidencias, preferencias)
     * @param heuristica función h(n)
     * @return el resultado con el camino, el coste y la traza
     */
    public ResultadoBusqueda buscar(Estacion origen, Estacion destino, Contexto contexto, Heuristica heuristica) {
        validarEstacion(origen, "origen");
        validarEstacion(destino, "destino");
        if (contexto == null || heuristica == null) {
            throw new IllegalArgumentException("La búsqueda necesita un contexto y una heurística");
        }
        FuncionCoste funcionCoste = new FuncionCoste(contexto);
        double hOrigen = estimar(heuristica, red.getEstados(origen).get(0), destino);
        ResultadoBusqueda resultado;
        if (!funcionCoste.esUtilizable(origen) || !funcionCoste.esUtilizable(destino)) {
            resultado = estacionNoValida(origen, destino, funcionCoste, heuristica, hOrigen);
        } else {
            resultado = buscarCamino(origen, destino, funcionCoste, heuristica, hOrigen);
        }
        return resultado;
    }

    private void validarEstacion(Estacion estacion, String papel) {
        if (estacion == null || !red.existeEstacion(estacion.getId())) {
            throw new IllegalArgumentException("La estación de " + papel + " debe pertenecer a la red");
        }
        if (red.getEstacion(estacion.getId()) != estacion) {
            throw new IllegalArgumentException("La estación de " + papel + " es distinta de la registrada en la red");
        }
    }

    private static double estimar(Heuristica heuristica, Estado estado, Estacion destino) {
        double h = heuristica.estimar(estado, destino);
        if (!Double.isFinite(h) || h < 0 || (estado.getEstacion().equals(destino) && h != 0)) {
            throw new IllegalArgumentException("La heurística debe ser finita, no negativa y cero en la meta");
        }
        return h;
    }

    // Si algún extremo está bloqueado, se intenta sugerir un par de estaciones utilizables.
    private ResultadoBusqueda estacionNoValida(Estacion origen, Estacion destino, FuncionCoste funcionCoste,
                                               Heuristica heuristica, double hOrigen) {
        String mensaje = "";
        if (!funcionCoste.esUtilizable(origen)) {
            mensaje = "Origen no válido: " + funcionCoste.motivoNoUtilizable(origen) + ".";
        }
        if (!funcionCoste.esUtilizable(destino)) {
            if (!mensaje.isEmpty()) {
                mensaje = mensaje + " ";
            }
            mensaje = mensaje + "Destino no válido: " + funcionCoste.motivoNoUtilizable(destino) + ".";
        }
        ResultadoBusqueda resultado = new ResultadoBusqueda(false, mensaje, origen, destino,
                new ArrayList<NodoBusqueda>(), new HashSet<Estado>(), 0, new ArrayList<PasoTraza>(),
                heuristica.getNombre(), hOrigen);
        Estacion[] sugerencias = new SugeridorEstaciones(red, funcionCoste).buscar(origen, destino);
        if (!funcionCoste.esUtilizable(origen)) {
            resultado.setSugerenciaOrigen(sugerencias[0]);
        }
        if (!funcionCoste.esUtilizable(destino)) {
            resultado.setSugerenciaDestino(sugerencias[1]);
        }
        return resultado;
    }

    private ResultadoBusqueda buscarCamino(Estacion origen, Estacion destino, FuncionCoste funcionCoste,
                                           Heuristica heuristica, double hOrigen) {
        // ABIERTA y CERRADA empiezan vacías.
        PriorityQueue<NodoBusqueda> abierta = new PriorityQueue<NodoBusqueda>();
        Set<Estado> cerrada = new LinkedHashSet<Estado>(); // conserva el orden de extracción válida
        Set<Estado> pendientes = new HashSet<Estado>(); // estados distintos en ABIERTA para la traza
        // Guardamos la menor g aceptada por estado para detectar mejoras y entradas antiguas.
        Map<Estado, Double> mejorG = new HashMap<Estado, Double>();
        List<PasoTraza> traza = new ArrayList<PasoTraza>();
        int generados = 0;

        // Cada línea del origen aporta un estado inicial con g = 0. En Cuauhtémoc podemos
        // empezar en L1 o L2 sin pagar un transbordo antes de subir al tren.
        for (Estado inicial : red.getEstados(origen)) {
            abierta.add(new NodoBusqueda(inicial, null, null, null, 0.0, estimar(heuristica, inicial, destino)));
            pendientes.add(inicial);
            mejorG.put(inicial, 0.0);
            generados++;
        }

        NodoBusqueda meta = null;
        int iteracion = 0;
        while (!abierta.isEmpty() && meta == null) {
            NodoBusqueda actual = abierta.poll();
            // Saltamos la entrada si el estado ya está cerrado o su g supera la mejor por más de EPSILON.
            boolean obsoleto = cerrada.contains(actual.getEstado())
                    || actual.getG() > mejorG.get(actual.getEstado()) + EPSILON;
            if (!obsoleto) {
                pendientes.remove(actual.getEstado());
                cerrada.add(actual.getEstado());
                iteracion++;
                int nuevos = 0;
                // Cualquier línea del destino sirve como meta. Terminamos al extraerla de
                // ABIERTA. Generarla solo descubre un camino candidato. La anotamos sin expandirla.
                if (actual.getEstado().getEstacion().equals(destino)) {
                    meta = actual;
                } else {
                    nuevos = expandir(actual, destino, abierta, cerrada, pendientes, mejorG, funcionCoste, heuristica);
                    generados = generados + nuevos;
                }
                traza.add(new PasoTraza(iteracion, actual.getEstado(), actual.getG(), actual.getH(),
                        pendientes.size(), cerrada.size(), nuevos, meta != null));
            }
        }

        ResultadoBusqueda resultado;
        if (meta != null) {
            String mensaje = "Ruta encontrada.";
            if (origen.equals(destino)) {
                mensaje = "El origen y el destino son la misma estación.";
            }
            resultado = new ResultadoBusqueda(true, mensaje, origen, destino, reconstruirCamino(meta), cerrada,
                    generados, traza, heuristica.getNombre(), hOrigen);
        } else {
            // Se han agotado los estados alcanzables con el contexto actual.
            resultado = new ResultadoBusqueda(false,
                    "No existe ninguna ruta entre " + origen.getNombre() + " y " + destino.getNombre()
                            + " con las condiciones actuales (incidencias o accesibilidad).",
                    origen, destino, new ArrayList<NodoBusqueda>(), cerrada, generados, traza,
                    heuristica.getNombre(), hOrigen);
        }
        return resultado;
    }

    /**
     * Examina los operadores que salen del estado actual y descarta las conexiones bloqueadas
     * y los destinos ya cerrados. Se encola el sucesor si el estado es nuevo o si su g mejora
     * la registrada en más de EPSILON. El nodo actual queda como padre para reconstruir el camino.
     *
     * @return número de nodos añadidos a ABIERTA
     */
    private int expandir(NodoBusqueda actual, Estacion destino, PriorityQueue<NodoBusqueda> abierta,
                         Set<Estado> cerrada, Set<Estado> pendientes, Map<Estado, Double> mejorG, FuncionCoste funcionCoste,
                         Heuristica heuristica) {
        int nuevos = 0;
        for (Arista arista : red.getSucesores(actual.getEstado())) {
            Estado siguiente = arista.getDestino();
            if (!cerrada.contains(siguiente)) {
                CosteArista coste = funcionCoste.coste(arista);
                if (!coste.esBloqueada()) {
                    double g = actual.getG() + coste.getTotal();          // g(m) = g(n) + c(n, m)
                    Double gConocida = mejorG.get(siguiente);
                    if (gConocida == null || g < gConocida - EPSILON) {
                        mejorG.put(siguiente, g);
                        abierta.add(new NodoBusqueda(siguiente, actual, arista, coste, g,
                                estimar(heuristica, siguiente, destino)));
                        pendientes.add(siguiente);
                        nuevos++;
                    }
                }
            }
        }
        return nuevos;
    }

    // Los padres llevan de la meta al origen. Invertimos el orden para recorrer la ruta.
    private static List<NodoBusqueda> reconstruirCamino(NodoBusqueda meta) {
        List<NodoBusqueda> alReves = new ArrayList<NodoBusqueda>();
        NodoBusqueda n = meta;
        while (n != null) {
            alReves.add(n);
            n = n.getPadre();
        }
        List<NodoBusqueda> camino = new ArrayList<NodoBusqueda>();
        for (int i = alReves.size() - 1; i >= 0; i--) {
            camino.add(alReves.get(i));
        }
        return camino;
    }

}
