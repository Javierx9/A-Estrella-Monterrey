package es.upm.ia.metrorrey.busqueda;

import es.upm.ia.metrorrey.modelo.Estacion;
import es.upm.ia.metrorrey.modelo.Linea;

import java.util.List;

/* Instrucción para cambiar de línea dentro de la misma estación. */
public class PasoTransbordo extends PasoItinerario {

    private final Estacion estacion;
    private final Linea deLinea;
    private final Linea aLinea;

    public PasoTransbordo(Estacion estacion, Linea deLinea, Linea aLinea, double segundos, List<String> avisos) {
        super(segundos, avisos);
        this.estacion = estacion;
        this.deLinea = deLinea;
        this.aLinea = aLinea;
    }

    public Estacion getEstacion() {
        return estacion;
    }

    public Linea getDeLinea() {
        return deLinea;
    }

    public Linea getALinea() {
        return aLinea;
    }

    @Override
    public boolean esTransbordo() {
        return true;
    }
}
