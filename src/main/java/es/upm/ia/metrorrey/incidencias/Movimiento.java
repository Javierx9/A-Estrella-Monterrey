package es.upm.ia.metrorrey.incidencias;

// Historial de puntos de un usuario: por qué, sobre qué y cuántos puntos
public final class Movimiento {

    private final String concepto;
    private final String detalle;
    private final int puntos;

    public Movimiento(String concepto, String detalle, int puntos) {
        this.concepto = concepto;
        this.detalle = detalle;
        this.puntos = puntos;
    }

    public String getConcepto() {
        return concepto;
    }

    // Incidencia o fecha a la que se refiere
    public String getDetalle() {
        return detalle;
    }

    public int getPuntos() {
        return puntos;
    }

    // Texto sobre puntos ganados o perdidos
    public String getPuntosConSigno() {
        String texto;
        if(puntos >= 0) {
            texto = "+" + puntos;
        } else {
            texto = "−" + (-puntos);
        }
        return texto;
    }
}
