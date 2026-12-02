package es.upm.ia.metrorrey.clima;

/** Condiciones meteorológicas que la búsqueda tiene en cuenta. */
public enum CondicionClima {
    DESPEJADO("Despejado"),
    LLUVIA("Lluvia"),
    TORMENTA("Tormenta"),
    CALOR_EXTREMO("Calor extremo");

    private final String etiqueta;

    CondicionClima(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
