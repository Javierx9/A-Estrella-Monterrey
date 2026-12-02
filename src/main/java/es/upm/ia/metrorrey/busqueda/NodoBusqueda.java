package es.upm.ia.metrorrey.busqueda;

import es.upm.ia.metrorrey.modelo.Arista;
import es.upm.ia.metrorrey.modelo.Estado;

/*
 * Un estado indica en qué estación y línea estamos. Un nodo representa un camino concreto
 * hasta ese estado y guarda el padre, la arista de llegada y su coste desglosado.
 *
 * g(n) acumula el coste del camino hasta el nodo y h(n) estima lo que falta hasta la meta.
 * ABIERTA ordena por f(n) = g(n) + h(n). A igual f se prefiere la menor h. Si persiste el
 * empate, se compara el texto del estado (nombre de estación y línea).
 */
public class NodoBusqueda implements Comparable<NodoBusqueda> {

    private final Estado estado;
    private final NodoBusqueda padre;
    private final Arista arista;
    private final CosteArista coste;
    private final double g;
    private final double h;

    /**
     * @param estado estado alcanzado
     * @param padre  nodo anterior (null en el nodo inicial)
     * @param arista arista recorrida desde el padre (null en el nodo inicial)
     * @param coste  desglose del coste de esa arista (null en el nodo inicial)
     * @param g      coste acumulado desde el origen
     * @param h      estimación hasta la meta
     */
    public NodoBusqueda(Estado estado, NodoBusqueda padre, Arista arista, CosteArista coste, double g, double h) {
        this.estado = estado;
        this.padre = padre;
        this.arista = arista;
        this.coste = coste;
        this.g = g;
        this.h = h;
    }

    public Estado getEstado() {
        return estado;
    }

    public NodoBusqueda getPadre() {
        return padre;
    }

    public Arista getArista() {
        return arista;
    }

    public CosteArista getCoste() {
        return coste;
    }

    public double getG() {
        return g;
    }

    public double getH() {
        return h;
    }

    public double getF() {
        return g + h;
    }

    @Override
    public int compareTo(NodoBusqueda otro) {
        int resultado = Double.compare(getF(), otro.getF());
        if (resultado == 0) {
            resultado = Double.compare(h, otro.h);
        }
        if (resultado == 0) {
            resultado = estado.toString().compareTo(otro.estado.toString());
        }
        return resultado;
    }

    @Override
    public String toString() {
        return estado + " g=" + g + " h=" + h;
    }
}
