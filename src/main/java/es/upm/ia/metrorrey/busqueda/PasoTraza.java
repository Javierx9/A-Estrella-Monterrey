package es.upm.ia.metrorrey.busqueda;

import es.upm.ia.metrorrey.modelo.Estado;

/*
 * Una fila por extracción válida de ABIERTA. Recoge el estado elegido, su g y su h,
 * los tamaños de ABIERTA y CERRADA tras ese paso y las entradas añadidas al expandir.
 * La meta entra en CERRADA y deja una fila con cero sucesores.
 */
public class PasoTraza {

    private final int iteracion;
    private final Estado estado;
    private final double g;
    private final double h;
    private final int tamanoAbierta;
    private final int tamanoCerrada;
    private final int nuevosSucesores;
    private final boolean esMeta;

    /**
     * @param iteracion       número de iteración (1, 2, ...)
     * @param estado          estado procesado (sale de ABIERTA y entra en CERRADA)
     * @param g               coste acumulado
     * @param h               heurística
     * @param tamanoAbierta   estados distintos pendientes después de añadir los sucesores
     * @param tamanoCerrada   estados en CERRADA
     * @param nuevosSucesores entradas añadidas a ABIERTA, incluidas mejoras de estados pendientes
     * @param esMeta          si el nodo procesado es la meta (fin sin expandirla)
     */
    public PasoTraza(int iteracion, Estado estado, double g, double h, int tamanoAbierta,
                     int tamanoCerrada, int nuevosSucesores, boolean esMeta) {
        this.iteracion = iteracion;
        this.estado = estado;
        this.g = g;
        this.h = h;
        this.tamanoAbierta = tamanoAbierta;
        this.tamanoCerrada = tamanoCerrada;
        this.nuevosSucesores = nuevosSucesores;
        this.esMeta = esMeta;
    }

    public int getIteracion() {
        return iteracion;
    }

    public Estado getEstado() {
        return estado;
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

    public int getTamanoAbierta() {
        return tamanoAbierta;
    }

    public int getTamanoCerrada() {
        return tamanoCerrada;
    }

    public int getNuevosSucesores() {
        return nuevosSucesores;
    }

    public boolean esMeta() {
        return esMeta;
    }
}
