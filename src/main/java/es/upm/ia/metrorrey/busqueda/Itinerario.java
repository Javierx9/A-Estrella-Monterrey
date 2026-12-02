package es.upm.ia.metrorrey.busqueda;

import es.upm.ia.metrorrey.incidencias.TipoIncidencia;
import es.upm.ia.metrorrey.modelo.Estacion;
import es.upm.ia.metrorrey.modelo.Linea;
import es.upm.ia.metrorrey.modelo.Red;
import es.upm.ia.metrorrey.Formato;

import java.util.ArrayList;
import java.util.List;

/*
 * Convierte el camino de A* en instrucciones para el usuario. Agrupa los tramos
 * seguidos de una línea y deja cada transbordo como un paso aparte. Usa las aristas
 * y los costes guardados en el camino para calcular los tiempos estimados. Consulta
 * también las incidencias para avisar de estaciones cerradas por las que pasa el tren.
 * La penalización por preferencia se guarda aparte del tiempo del recorrido.
 */
public class Itinerario {

    private final List<PasoItinerario> pasos;
    private final double tiempoRealSegundos;
    private final double penalizacionSegundos;
    private final int transbordos;
    private final int paradas;

    private Itinerario(List<PasoItinerario> pasos, double tiempoRealSegundos, double penalizacionSegundos,
                       int transbordos, int paradas) {
        this.pasos = pasos;
        this.tiempoRealSegundos = tiempoRealSegundos;
        this.penalizacionSegundos = penalizacionSegundos;
        this.transbordos = transbordos;
        this.paradas = paradas;
    }

    public List<PasoItinerario> getPasos() {
        return new ArrayList<PasoItinerario>(pasos);
    }

    public double getTiempoRealSegundos() {
        return tiempoRealSegundos;
    }

    public double getPenalizacionSegundos() {
        return penalizacionSegundos;
    }

    public int getTransbordos() {
        return transbordos;
    }

    public int getParadas() {
        return paradas;
    }

    /** @throws IllegalArgumentException si no hay una ruta encontrada o faltan la red o el contexto */
    public static Itinerario construir(ResultadoBusqueda resultado, Red red, Contexto contexto) {
        if (resultado == null || !resultado.hayRuta() || red == null || contexto == null) {
            throw new IllegalArgumentException("El itinerario necesita una ruta encontrada, una red y un contexto");
        }
        FuncionCoste funcionCoste = new FuncionCoste(contexto);
        List<NodoBusqueda> nodos = resultado.getPasos();
        List<PasoItinerario> pasos = new ArrayList<PasoItinerario>();
        int totalParadas = 0;
        int i = 0;
        while (i < nodos.size()) {
            if (nodos.get(i).getArista().esTransbordo()) {
                pasos.add(crearTransbordo(nodos.get(i), contexto));
                i++;
            } else {
                int primero = i;
                while (i < nodos.size() && !nodos.get(i).getArista().esTransbordo()) {
                    i++;
                }
                PasoViaje viaje = crearViaje(nodos, primero, i, red, contexto, funcionCoste);
                pasos.add(viaje);
                totalParadas = totalParadas + viaje.getParadas();
            }
        }
        return new Itinerario(pasos, resultado.getTiempoReal(), resultado.getPenalizacionPreferencia(),
                resultado.getTransbordos(), totalParadas);
    }

    private static PasoTransbordo crearTransbordo(NodoBusqueda nodo, Contexto contexto) {
        CosteArista coste = nodo.getCoste();
        List<String> avisos = new ArrayList<String>();
        if (contexto.hayMovilidadReducida()) {
            avisos.add("Recorrido adaptado con ascensores.");
        }
        if (coste.getClima() > 0) {
            avisos.add(contexto.getClima().getEtiqueta() + ": +" + Formato.duracion(coste.getClima())
                    + " (transbordo al aire libre).");
        }
        if (coste.getIncidencias() > 0) {
            avisos.add("Escalera mecánica averiada: +" + Formato.duracion(coste.getIncidencias()) + ".");
        }
        return new PasoTransbordo(nodo.getArista().getOrigen().getEstacion(), nodo.getArista().getOrigen().getLinea(),
                nodo.getArista().getDestino().getLinea(), coste.getTiempoReal(), avisos);
    }

    // El índice fin marca el primer nodo que queda fuera de este viaje.
    private static PasoViaje crearViaje(List<NodoBusqueda> nodos, int primero, int fin, Red red,
                                        Contexto contexto, FuncionCoste funcionCoste) {
        Linea linea = nodos.get(primero).getArista().getOrigen().getLinea();
        Estacion desde = nodos.get(primero).getArista().getOrigen().getEstacion();
        Estacion hasta = nodos.get(fin - 1).getArista().getDestino().getEstacion();
        double segundos = 0;
        double clima = 0;
        int paradas = 0;
        List<String> avisos = new ArrayList<String>();
        for (int k = primero; k < fin; k++) {
            NodoBusqueda tramo = nodos.get(k);
            CosteArista coste = tramo.getCoste();
            segundos = segundos + coste.getTiempoReal();
            clima = clima + coste.getClima();
            if (coste.getIncidencias() > 0) {
                avisos.add("Retraso entre " + tramo.getArista().getOrigen().getEstacion().getNombre() + " y "
                        + tramo.getArista().getDestino().getEstacion().getNombre() + ": +"
                        + Formato.duracion(coste.getIncidencias()) + ".");
            }
            // Si el tren atraviesa una estación intermedia cerrada, avisamos y no la contamos como parada.
            Estacion llegada = tramo.getArista().getDestino().getEstacion();
            if (k < fin - 1 && funcionCoste.tieneIncidencia(llegada, TipoIncidencia.ESTACION_CERRADA)) {
                avisos.add("El tren pasa sin parar por " + llegada.getNombre() + " (cerrada).");
            } else {
                paradas++;
            }
        }
        if (clima > 0) {
            avisos.add(0, contexto.getClima().getEtiqueta() + ": +" + Formato.duracion(clima) + " por circular en superficie.");
        }
        return new PasoViaje(linea, desde, hasta, red.terminalHacia(linea, desde, hasta), paradas, segundos, avisos);
    }
}
