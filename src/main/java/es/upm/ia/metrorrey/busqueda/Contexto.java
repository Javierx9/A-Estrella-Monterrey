package es.upm.ia.metrorrey.busqueda;

import es.upm.ia.metrorrey.clima.CondicionClima;
import es.upm.ia.metrorrey.incidencias.Incidencia;

import java.util.ArrayList;
import java.util.List;

/*
 * Datos del viaje que usa FuncionCoste al evaluar una transición. La movilidad reducida
 * condiciona el acceso y el tiempo de transbordo. El clima y las incidencias pueden
 * afectar al recorrido, y la preferencia por evitar transbordos añade coste por cada cambio
 * de línea. La lista de incidencias se copia al entrar y al salir del contexto.
 */
public class Contexto {

    private final boolean movilidadReducida;
    private final CondicionClima clima;
    private final List<Incidencia> incidencias;
    private final int penalizacionTransbordoSegundos;

    /**
     * @param movilidadReducida              el usuario necesita itinerarios adaptados
     * @param clima                          condición meteorológica
     * @param incidencias                    incidencias activas
     * @param penalizacionTransbordoSegundos coste extra por transbordo elegido por el usuario
     *                                       (no es tiempo real; sirve para evitar transbordos)
     * @throws IllegalArgumentException si falta el clima o la lista de incidencias, la lista
     *                                  contiene algún elemento nulo o la penalización es negativa
     */
    public Contexto(boolean movilidadReducida, CondicionClima clima, List<Incidencia> incidencias,
                    int penalizacionTransbordoSegundos) {
        if (clima == null) {
            throw new IllegalArgumentException("Falta el clima");
        }
        if (incidencias == null) {
            throw new IllegalArgumentException("Falta la lista de incidencias");
        }
        for (Incidencia incidencia : incidencias) {
            if (incidencia == null) {
                throw new IllegalArgumentException("La lista de incidencias contiene un elemento nulo");
            }
        }
        if (penalizacionTransbordoSegundos < 0) {
            throw new IllegalArgumentException("La penalización por transbordo no puede ser negativa");
        }
        this.movilidadReducida = movilidadReducida;
        this.clima = clima;
        this.incidencias = new ArrayList<Incidencia>(incidencias);
        this.penalizacionTransbordoSegundos = penalizacionTransbordoSegundos;
    }

    /** Sin movilidad reducida, despejado, sin incidencias y sin penalización. */
    public static Contexto porDefecto() {
        return new Contexto(false, CondicionClima.DESPEJADO, new ArrayList<Incidencia>(), 0);
    }

    public boolean hayMovilidadReducida() {
        return movilidadReducida;
    }

    public CondicionClima getClima() {
        return clima;
    }

    public List<Incidencia> getIncidencias() {
        return new ArrayList<Incidencia>(incidencias);
    }

    public int getPenalizacionTransbordoSegundos() {
        return penalizacionTransbordoSegundos;
    }
}
