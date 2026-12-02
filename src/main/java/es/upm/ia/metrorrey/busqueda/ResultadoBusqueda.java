package es.upm.ia.metrorrey.busqueda;

import es.upm.ia.metrorrey.modelo.Estacion;
import es.upm.ia.metrorrey.modelo.Estado;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/*
 * A* devuelve el camino desde un estado inicial hasta la meta, con un nodo por estado
 * del camino y la arista de llegada de cada nodo salvo el inicial. También devuelve
 * CERRADA en orden de extracción válida y la traza de la búsqueda. El coste del camino
 * es la g de la meta, con las preferencias incluidas. Si no hay ruta, el camino queda
 * vacío y el mensaje indica el motivo.
 */
public class ResultadoBusqueda {

    private final boolean encontrada;
    private final String mensaje;
    private final Estacion origen;
    private final Estacion destino;
    private final List<NodoBusqueda> camino;
    private final Set<Estado> cerrada;
    private final int nodosGenerados;
    private final List<PasoTraza> traza;
    private final String heuristica;
    private final double hOrigen;
    private Estacion sugerenciaOrigen;
    private Estacion sugerenciaDestino;

    /**
     * @param encontrada     si hay ruta
     * @param mensaje        explicación (sobre todo si no hay ruta)
     * @param origen         estación de origen pedida
     * @param destino        estación de destino pedida
     * @param camino         nodos desde el origen hasta la meta (vacío si no hay ruta)
     * @param cerrada        estados procesados (lista CERRADA), incluida la meta si se alcanza
     * @param nodosGenerados entradas añadidas a ABIERTA, incluidos los iniciales y las mejoras
     * @param traza          iteraciones de A*
     * @param heuristica     nombre de la heurística usada
     * @param hOrigen        h del primer estado del origen en el orden de líneas de la red
     */
    public ResultadoBusqueda(boolean encontrada, String mensaje, Estacion origen, Estacion destino,
                             List<NodoBusqueda> camino, Set<Estado> cerrada, int nodosGenerados,
                             List<PasoTraza> traza, String heuristica, double hOrigen) {
        this.encontrada = encontrada;
        this.mensaje = mensaje;
        this.origen = origen;
        this.destino = destino;
        this.camino = new ArrayList<NodoBusqueda>(camino);
        this.cerrada = new LinkedHashSet<Estado>(cerrada);
        this.nodosGenerados = nodosGenerados;
        this.traza = new ArrayList<PasoTraza>(traza);
        this.heuristica = heuristica;
        this.hOrigen = hOrigen;
        this.sugerenciaOrigen = null;
        this.sugerenciaDestino = null;
    }

    public boolean hayRuta() {
        return encontrada;
    }

    public String getMensaje() {
        return mensaje;
    }

    public Estacion getOrigen() {
        return origen;
    }

    public Estacion getDestino() {
        return destino;
    }

    public List<NodoBusqueda> getCamino() {
        return new ArrayList<NodoBusqueda>(camino);
    }

    /** Estados cuyos sucesores se han examinado; la meta se procesa sin expandirla. */
    public int getNodosExpandidos() {
        int total = cerrada.size();
        if (encontrada && total > 0) {
            total--;
        }
        return total;
    }

    /** Extracciones válidas de ABIERTA: incluye la meta y excluye entradas obsoletas. */
    public int getNodosProcesados() {
        return cerrada.size();
    }

    public int getNodosGenerados() {
        return nodosGenerados;
    }

    public List<PasoTraza> getTraza() {
        return new ArrayList<PasoTraza>(traza);
    }

    public String getHeuristica() {
        return heuristica;
    }

    public double getHOrigen() {
        return hOrigen;
    }

    /** Estación alternativa si el origen no se puede usar, o null si no hay sugerencia. */
    public Estacion getSugerenciaOrigen() {
        return sugerenciaOrigen;
    }

    /** Estación alternativa si el destino no se puede usar, o null si no hay sugerencia. */
    public Estacion getSugerenciaDestino() {
        return sugerenciaDestino;
    }

    public void setSugerenciaOrigen(Estacion sugerencia) {
        this.sugerenciaOrigen = sugerencia;
    }

    public void setSugerenciaDestino(Estacion sugerencia) {
        this.sugerenciaDestino = sugerencia;
    }

    /** Estados procesados (lista CERRADA), en orden de extracción válida de ABIERTA. */
    public List<Estado> getCerrada() {
        return new ArrayList<Estado>(cerrada);
    }

    /** Estaciones con algún estado procesado, incluida la meta (para dibujarlas en el mapa). */
    public Set<Estacion> getEstacionesExploradas() {
        Set<Estacion> estaciones = new LinkedHashSet<Estacion>();
        for (Estado e : cerrada) {
            estaciones.add(e.getEstacion());
        }
        return estaciones;
    }

    public double getCoste() {
        double coste = 0;
        if (!camino.isEmpty()) {
            coste = camino.get(camino.size() - 1).getG();
        }
        return coste;
    }

    /** Nodos del camino excepto el inicial: cada uno lleva la arista por la que se llegó. */
    public List<NodoBusqueda> getPasos() {
        List<NodoBusqueda> pasos = new ArrayList<NodoBusqueda>();
        for (int i = 1; i < camino.size(); i++) {
            pasos.add(camino.get(i));
        }
        return pasos;
    }

    public int getTransbordos() {
        int contador = 0;
        for (NodoBusqueda nodo : getPasos()) {
            if (nodo.getArista().esTransbordo()) {
                contador++;
            }
        }
        return contador;
    }

    public double getTiempoReal() {
        double total = 0;
        for (NodoBusqueda nodo : getPasos()) {
            total = total + nodo.getCoste().getTiempoReal();
        }
        return total;
    }

    public double getTiempoBaseTramos() {
        double total = 0;
        for (NodoBusqueda nodo : getPasos()) {
            if (!nodo.getArista().esTransbordo()) {
                total = total + nodo.getCoste().getBase();
            }
        }
        return total;
    }

    public double getTiempoBaseTransbordos() {
        double total = 0;
        for (NodoBusqueda nodo : getPasos()) {
            if (nodo.getArista().esTransbordo()) {
                total = total + nodo.getCoste().getBase();
            }
        }
        return total;
    }

    public double getExtraClima() {
        double total = 0;
        for (NodoBusqueda nodo : getPasos()) {
            total = total + nodo.getCoste().getClima();
        }
        return total;
    }

    public double getExtraIncidencias() {
        double total = 0;
        for (NodoBusqueda nodo : getPasos()) {
            total = total + nodo.getCoste().getIncidencias();
        }
        return total;
    }

    public double getPenalizacionPreferencia() {
        double total = 0;
        for (NodoBusqueda nodo : getPasos()) {
            total = total + nodo.getCoste().getPreferencia();
        }
        return total;
    }
}
