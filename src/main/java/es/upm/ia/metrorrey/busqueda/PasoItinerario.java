package es.upm.ia.metrorrey.busqueda;

import java.util.ArrayList;
import java.util.List;

/*
 * Paso de las instrucciones del itinerario, ya sea un viaje en tren o un cambio
 * de línea. Guarda el tiempo estimado en segundos, sin penalización por preferencia,
 * y los avisos que se muestran para ese paso.
 */
public abstract class PasoItinerario {

    private final double segundos;
    private final List<String> avisos;

    protected PasoItinerario(double segundos, List<String> avisos) {
        this.segundos = segundos;
        this.avisos = new ArrayList<String>(avisos);
    }

    public double getSegundos() {
        return segundos;
    }

    public List<String> getAvisos() {
        return new ArrayList<String>(avisos);
    }

    public abstract boolean esTransbordo();
}
