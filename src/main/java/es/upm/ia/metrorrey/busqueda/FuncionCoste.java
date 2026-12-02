package es.upm.ia.metrorrey.busqueda;

import es.upm.ia.metrorrey.incidencias.Incidencia;
import es.upm.ia.metrorrey.incidencias.TipoIncidencia;
import es.upm.ia.metrorrey.modelo.Arista;
import es.upm.ia.metrorrey.modelo.Estacion;

import java.util.List;

/*
 * Calcula c(n,m), el coste de aplicar un operador en el contexto del viaje. Al generar
 * sucesores se descartan las aristas bloqueadas. En una transición utilizable se suma
 * c(n,m) al coste acumulado g(n) para obtener g(m).
 * Las incidencias y preferencias se aplican durante la búsqueda sobre el mismo grafo.
 *
 * En un tramo, la base es el tiempo de los datos. Si se trata como tramo en superficie,
 * el clima añade base * (factor - 1). Se suman los retrasos del tramo, y un corte impide
 * usarlo. Un tren puede pasar por una estación cerrada.
 *
 * En un transbordo, la base es el tiempo normal o el adaptado. El clima añade segundos
 * si la estación no es subterránea. En el recorrido normal se suman los retrasos por
 * averías de escalera. Un cierre bloquea el transbordo. Con movilidad reducida se exige
 * que el enlace entre líneas sea accesible y que el ascensor no esté averiado.
 *
 * El acceso desde la calle se comprueba en el origen y el destino con los datos de la
 * estación. Para cambiar de línea se comprueba el enlace interno con los datos de la arista.
 *
 * Base, clima e incidencias forman el tiempo estimado del recorrido. La preferencia por
 * evitar transbordos añade segundos al coste de optimización de cada cambio de línea.
 */
public class FuncionCoste {

    private final Contexto contexto;
    private final List<Incidencia> incidencias;

    public FuncionCoste(Contexto contexto) {
        if (contexto == null) {
            throw new IllegalArgumentException("Falta el contexto del coste");
        }
        this.contexto = contexto;
        this.incidencias = contexto.getIncidencias();
    }

    /**
     * @return el coste desglosado, o un coste bloqueado si la arista no se puede usar
     */
    public CosteArista coste(Arista arista) {
        if (arista == null) {
            throw new IllegalArgumentException("Falta la arista cuyo coste se calcula");
        }
        CosteArista coste;
        if (arista.esTransbordo()) {
            coste = costeTransbordo(arista);
        } else {
            coste = costeTramo(arista);
        }
        return coste;
    }

    private CosteArista costeTramo(Arista arista) {
        Incidencia corte = incidenciaQueCorta(arista);
        CosteArista coste;
        if (corte != null) {
            coste = CosteArista.bloqueada("Tramo cortado: " + corte.getUbicacion());
        } else {
            double base = arista.getSegundos();
            // Solo consideramos subterráneos los tramos con ambas estaciones bajo tierra.
            boolean subterraneo = arista.getOrigen().getEstacion().esSubterranea()
                    && arista.getDestino().getEstacion().esSubterranea();
            double clima = 0;
            if (!subterraneo) {
                clima = base * (ParametrosCoste.factorTramoEnSuperficie(contexto.getClima()) - 1.0);
            }
            coste = CosteArista.conTiempos(base, clima, retrasosEnTramo(arista), 0);
        }
        return coste;
    }

    private CosteArista costeTransbordo(Arista arista) {
        Estacion estacion = arista.getOrigen().getEstacion();
        boolean movilidadReducida = contexto.hayMovilidadReducida();
        CosteArista coste;
        if (tieneIncidencia(estacion, TipoIncidencia.ESTACION_CERRADA)) {
            coste = CosteArista.bloqueada("Estación cerrada: no se puede hacer transbordo en " + estacion.getNombre());
        } else if (movilidadReducida && !arista.esAccesible()) {
            coste = CosteArista.bloqueada("Transbordo no adaptado en " + estacion.getNombre());
        } else if (movilidadReducida && tieneIncidencia(estacion, TipoIncidencia.ASCENSOR_AVERIADO)) {
            coste = CosteArista.bloqueada("Ascensor averiado en " + estacion.getNombre());
        } else {
            double base;
            double extra;
            if (movilidadReducida) {
                base = arista.getSegundosMovilidadReducida();
                extra = 0; // La incidencia de escalera solo añade tiempo al recorrido normal.
            } else {
                base = arista.getSegundos();
                extra = segundosDeIncidencias(estacion, TipoIncidencia.ESCALERA_AVERIADA);
            }
            double clima = 0;
            if (!estacion.esSubterranea()) {
                clima = ParametrosCoste.extraTransbordoAlAireLibre(contexto.getClima(), movilidadReducida);
            }
            coste = CosteArista.conTiempos(base, clima, extra, contexto.getPenalizacionTransbordoSegundos());
        }
        return coste;
    }

    /**
     * Si se puede subir o bajar en una estación (origen o destino del viaje).
     * No se puede si está cerrada, o con movilidad reducida si no está adaptada o tiene el ascensor averiado.
     */
    public boolean esUtilizable(Estacion estacion) {
        boolean cerrada = tieneIncidencia(estacion, TipoIncidencia.ESTACION_CERRADA);
        boolean sinAcceso = contexto.hayMovilidadReducida()
                && (!estacion.esAccesible() || tieneIncidencia(estacion, TipoIncidencia.ASCENSOR_AVERIADO));
        return !cerrada && !sinAcceso;
    }

    /**
     * Explica por qué no se puede usar una estación.
     *
     * @throws IllegalArgumentException si la estación sí se puede usar (precondición: !esUtilizable)
     */
    public String motivoNoUtilizable(Estacion estacion) {
        String motivo;
        if (tieneIncidencia(estacion, TipoIncidencia.ESTACION_CERRADA)) {
            motivo = estacion.getNombre() + " está cerrada";
        } else if (contexto.hayMovilidadReducida() && !estacion.esAccesible()) {
            motivo = estacion.getNombre() + " no está adaptada para movilidad reducida";
        } else if (contexto.hayMovilidadReducida() && tieneIncidencia(estacion, TipoIncidencia.ASCENSOR_AVERIADO)) {
            motivo = estacion.getNombre() + " tiene el ascensor averiado";
        } else {
            throw new IllegalArgumentException(estacion.getNombre() + " sí se puede usar");
        }
        return motivo;
    }

    public boolean tieneIncidencia(Estacion estacion, TipoIncidencia tipo) {
        boolean encontrada = false;
        int i = 0;
        while (i < incidencias.size() && !encontrada) {
            Incidencia incidencia = incidencias.get(i);
            if (incidencia.getTipo() == tipo && incidencia.afectaEstacion(estacion)) {
                encontrada = true;
            } else {
                i++;
            }
        }
        return encontrada;
    }

    // El primer corte que afecta al tramo aporta el motivo de bloqueo.
    private Incidencia incidenciaQueCorta(Arista arista) {
        Incidencia encontrada = null;
        int i = 0;
        while (i < incidencias.size() && encontrada == null) {
            Incidencia incidencia = incidencias.get(i);
            if (incidencia.getTipo() == TipoIncidencia.TRAMO_CORTADO && incidencia.afectaTramo(arista)) {
                encontrada = incidencia;
            }
            i++;
        }
        return encontrada;
    }

    private double retrasosEnTramo(Arista arista) {
        double total = 0;
        for (Incidencia incidencia : incidencias) {
            if (incidencia.getTipo() == TipoIncidencia.RETRASO_TRAMO && incidencia.afectaTramo(arista)) {
                total = total + incidencia.getSegundosExtra();
            }
        }
        return total;
    }

    private double segundosDeIncidencias(Estacion estacion, TipoIncidencia tipo) {
        double total = 0;
        for (Incidencia incidencia : incidencias) {
            if (incidencia.getTipo() == tipo && incidencia.afectaEstacion(estacion)) {
                total = total + incidencia.getSegundosExtra();
            }
        }
        return total;
    }
}
