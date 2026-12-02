package es.upm.ia.metrorrey.modelo;

// Líneas de metro contempladas en la práctica: L1, L2 y L3.
 
public enum Linea {
    L1("Línea 1", "#F2A81D", "#2B2100"),
    L2("Línea 2", "#43A047", "#FFFFFF"),
    L3("Línea 3", "#E4572E", "#FFFFFF");

    // Guardamos el nombre y los colores para usarlos después en el mapa.
    private final String nombre;
    private final String color;
    private final String colorTexto;

    // Aquí asignamos a cada línea su nombre y los colores que tendrá en la interfaz.
    Linea(String nombre, String color, String colorTexto) {
        this.nombre = nombre;
        this.color = color;
        this.colorTexto = colorTexto;
    }

    public String getNombre() {
        return nombre;
    }

    // Color de la línea en el mapa (formato "#RRGGBB"). 
    public String getColor() {
        return color;
    }

    // Color del texto que se escribe sobre el color de la línea. 
    public String getColorTexto() {
        return colorTexto;
    }

    /**
     * Convierte el texto de los CSV en una línea.
     *
     * @param texto "L1", "L2" o "L3"
     * @return la línea correspondiente
     * @throws IllegalArgumentException si el texto no corresponde a ninguna línea
     */
    public static Linea desdeTexto(String texto) {
        Linea linea;
        if ("L1".equals(texto)) {
            linea = L1;
        } else if ("L2".equals(texto)) {
            linea = L2;
        } else if ("L3".equals(texto)) {
            linea = L3;
        } else {
            throw new IllegalArgumentException("Línea desconocida: '" + texto + "'");
        }
        return linea;
    }
}
