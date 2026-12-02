package es.upm.ia.metrorrey.incidencias;

import es.upm.ia.metrorrey.modelo.Arista;
import es.upm.ia.metrorrey.modelo.Estacion;
import es.upm.ia.metrorrey.modelo.Linea;
import es.upm.ia.metrorrey.Formato;

import java.util.Objects;

// En esta clase representamos la incidencia registrada por el usuario
public class Incidencia {

    private final TipoIncidencia tipo;
    private final Linea linea;
    private final Estacion estacion;
    private final Estacion estacion2;
    private final int segundosExtra;
    private final String descripcion;


    public Incidencia(TipoIncidencia tipo, Linea linea, Estacion estacion, Estacion estacion2,
                      int segundosExtra, String descripcion) {
        if (tipo == null || estacion == null) {
            throw new IllegalArgumentException("Una incidencia necesita tipo y estación");
        }
        if (tipo.esDeTramo() && (linea == null || estacion2 == null || estacion.equals(estacion2))) {
            throw new IllegalArgumentException("Una incidencia de tramo necesita una línea y dos estaciones distintas");
        }
        if (tipo.usaSegundos() && segundosExtra <= 0) {
            throw new IllegalArgumentException("El tiempo añadido debe ser positivo");
        }
        this.tipo = tipo;
        this.estacion = estacion;
        if (tipo.esDeTramo()) {
            this.linea = linea;
            this.estacion2 = estacion2;
        } else {
            this.linea = null;
            this.estacion2 = null;
        }
        if (tipo.usaSegundos()) {
            this.segundosExtra = segundosExtra;
        } else {
            this.segundosExtra = 0;
        }
        if (descripcion == null) {
            this.descripcion = "";
        } else {
            this.descripcion = descripcion.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ').strip();
        }
    }

    // Crea una incidencia en un tramo(arista)
    public static Incidencia enTramo(TipoIncidencia tipo, Arista tramo, int segundosExtra, String descripcion) {
        if (tipo == null || !tipo.esDeTramo() || tramo == null) {
            throw new IllegalArgumentException("La incidencia necesita un tipo de tramo y un tramo");
        }
        if (tramo.esTransbordo()) { // necesitamos tener en cuenta que no es un trasbordo
            throw new IllegalArgumentException("Se esperaba un tramo, no un transbordo");
        }
        return new Incidencia(tipo, tramo.getOrigen().getLinea(), tramo.getOrigen().getEstacion(),
                tramo.getDestino().getEstacion(), segundosExtra, descripcion);
    }

    // Crea una incidencia en una estacion
    public static Incidencia enEstacion(TipoIncidencia tipo, Estacion estacion, int segundosExtra, String descripcion) {
        if (tipo == null || tipo.esDeTramo()) {
            throw new IllegalArgumentException("Se esperaba un tipo de incidencia de estación");
        }
        return new Incidencia(tipo, null, estacion, null, segundosExtra, descripcion);
    }

    // Geters y seters de cada metodo

    public TipoIncidencia getTipo() {
        return tipo;
    }

    public Linea getLinea() {
        return linea;
    }

    public Estacion getEstacion() {
        return estacion;
    }

    public Estacion getEstacion2() {
        return estacion2;
    }

    public int getSegundosExtra() {
        return segundosExtra;
    }

    public String getDescripcion() {
        return descripcion;
    }

    /* Devuelve true si es de tramo, de la misma línea y entre las mismas dos estaciones
     en cualquiera de los dos sentidos */
    public boolean afectaTramo(Arista arista) {
        boolean afecta = false;
        if (tipo.esDeTramo() && !arista.esTransbordo() && arista.getOrigen().getLinea() == linea) {
            Estacion a = arista.getOrigen().getEstacion();
            Estacion b = arista.getDestino().getEstacion();
            afecta = (a.equals(estacion) && b.equals(estacion2)) || (a.equals(estacion2) && b.equals(estacion));
        }
        return afecta;
    }

    // Devuelve true si la incidencia es de una estacion y es "e"
    public boolean afectaEstacion(Estacion e) {
        return !tipo.esDeTramo() && estacion.equals(e);
    }

    // Devuelve el tramo o el nombre de la estacion en el que estoy
    public String getUbicacion() {
        String ubicacion;
        if (tipo.esDeTramo()) {
            ubicacion = linea.name() + " -> " + estacion.getNombre() + " – " + estacion2.getNombre();
        } else {
            ubicacion = estacion.getNombre();
        }
        return ubicacion;
    }

    // Resumen de la incidencia para devolverlo en el toString()
    public String getResumen() {
        String texto = tipo.getEtiqueta() + ": " + getUbicacion();
        if(tipo.usaSegundos()) {
            texto = texto + " (+" + Formato.duracion(segundosExtra) + ")";
        }
        return texto;
    }

    /* Con el equals de java no era suficiente para comparar porque no queremos que compare
    si las dos variables apuntan a una misma direccion de mem, sino ver si las dos incidencias
    comparadas tienen los mismos datos */
    @Override
    public boolean equals(Object otro) {
        boolean iguales;
        if(this == otro) {
            iguales = true;
        } else if(otro == null || getClass() != otro.getClass()) {
            iguales = false;
        } else {
            Incidencia i = (Incidencia) otro;   // necesitamos el casteo porque otro es Object
            if(tipo == i.tipo && linea == i.linea && estacion.equals(i.estacion)
                    && Objects.equals(estacion2, i.estacion2)
                    && segundosExtra == i.segundosExtra && descripcion.equals(i.descripcion)) {
                iguales = true;
            } else {
                iguales = false;
            }
        }
        return iguales;
    }

    // Sobrescribimos el hash para que cuando dos incidencias sean iguales, tengan el mismo hash tambien
    @Override
    public int hashCode() {
        return Objects.hash(tipo, linea, estacion, estacion2, segundosExtra, descripcion);
    }

    @Override
    public String toString() {
        return getResumen();
    }
}
