package es.upm.ia.metrorrey.busqueda;

import es.upm.ia.metrorrey.modelo.Estacion;
import es.upm.ia.metrorrey.modelo.Linea;

import java.util.List;

/*
 * Agrupa los tramos seguidos en una misma línea. La dirección es la terminal que
 * identifica el sentido del tren. Las paradas cuentan las llegadas, incluida la última,
 * salvo las estaciones intermedias cerradas por las que pasa el tren.
 */
public class PasoViaje extends PasoItinerario {

    private final Linea linea;
    private final Estacion desde;
    private final Estacion hasta;
    private final Estacion direccion;
    private final int paradas;

    public PasoViaje(Linea linea, Estacion desde, Estacion hasta, Estacion direccion, int paradas,
                     double segundos, List<String> avisos) {
        super(segundos, avisos);
        this.linea = linea;
        this.desde = desde;
        this.hasta = hasta;
        this.direccion = direccion;
        this.paradas = paradas;
    }

    public Linea getLinea() {
        return linea;
    }

    public Estacion getDesde() {
        return desde;
    }

    public Estacion getHasta() {
        return hasta;
    }

    public Estacion getDireccion() {
        return direccion;
    }

    public int getParadas() {
        return paradas;
    }

    @Override
    public boolean esTransbordo() {
        return false;
    }
}
