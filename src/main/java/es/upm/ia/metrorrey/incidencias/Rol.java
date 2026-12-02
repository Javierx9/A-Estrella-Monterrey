package es.upm.ia.metrorrey.incidencias;

/* Papel de cada cuenta en el sistema de reportes.
   El usuario reporta incidencias, confirma que siguen ahí o avisa de que ya no están, y canjea puntos.
   El personal de la estación va a comprobar una incidencia cuando se lo pide el administrador.
   El administrador pide esas comprobaciones y decide al final si la incidencia está resuelta o era falsa.
   Solo el usuario normal gana puntos */
public enum Rol {

    USUARIO("usuario", "Usuario"),
    PERSONAL("personal", "Personal de la estación"),
    ADMIN("admin", "Administrador");

    private final String texto;
    private final String etiqueta;

    Rol(String texto, String etiqueta) {
        this.texto = texto;
        this.etiqueta = etiqueta;
    }

    // Texto con el que se guarda el rol en usuarios.csv
    public String getTexto() {
        return texto;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    // Pasa el texto del CSV a su rol. Si no es ninguno de los tres lanza una excepción
    public static Rol desdeTexto(String texto) {
        Rol encontrado = null;
        for (Rol r : values()) {
            if (r.texto.equals(texto)) {
                encontrado = r;
            }
        }
        if (encontrado == null) {
            throw new IllegalArgumentException("rol desconocido '" + texto + "'");
        }
        return encontrado;
    }
}
