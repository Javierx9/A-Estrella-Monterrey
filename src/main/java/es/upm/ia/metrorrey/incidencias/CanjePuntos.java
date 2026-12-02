package es.upm.ia.metrorrey.incidencias;

/* Recompensas que se pueden conseguir con los puntos de las incidencias.
   Las tarjetas regalo de tiendas online no están aquí porque cada una tiene un coste distinto */
public enum CanjePuntos {

    BONO_10_VIAJES("Bono de 10 viajes", 200),
    BONO_1_MES("Bono de 1 mes", 350);

    private final String nombre;
    private final int puntos;

    CanjePuntos(String nombre, int puntos) {
        this.nombre = nombre;
        this.puntos = puntos;
    }

    public String getNombre() {
        return nombre;
    }

    // Puntos que cuesta canjearla
    public int getPuntos() {
        return puntos;
    }
}
