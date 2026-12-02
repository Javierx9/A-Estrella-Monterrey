package es.upm.ia.metrorrey.incidencias;

/* Cuenta del sistema de reportes y puntos. Una vez creada no cambia.
   Su rol decide lo que puede hacer: los usuarios reportan, confirman y ganan puntos, el personal
   comprueba las incidencias y el administrador tiene la decisión final.
   Cada usuario puede tener una ruta habitual que la aplicación carga al elegirlo */
public final class Usuario {

    private final String id;
    private final String nombre;
    private final Rol rol;
    private final String origen;  // estaciones de su ruta habitual, vacías si no tiene
    private final String destino;

    // Usuario sin ruta habitual
    public Usuario(String id, String nombre, Rol rol) {
        this(id, nombre, rol, "", "");
    }

    // Usuario con ruta habitual. Origen y destino van los dos vacíos o los dos rellenos y distintos
    public Usuario(String id, String nombre, Rol rol, String origen, String destino) {
        if (!esIdValido(id) || nombre == null || nombre.isBlank() || rol == null || origen == null || destino == null) {
            throw new IllegalArgumentException("Usuario no válido: '" + id + "'");
        }
        boolean sinRuta = origen.isEmpty() && destino.isEmpty();
        boolean conRuta = esIdValido(origen) && esIdValido(destino) && !origen.equals(destino);
        if (!sinRuta && !conRuta) {
            throw new IllegalArgumentException("La ruta habitual de '" + id + "' necesita un origen y un destino distintos");
        }
        this.id = id;
        this.nombre = nombre.strip();
        this.rol = rol;
        this.origen = origen;
        this.destino = destino;
    }

    // Los ids solo llevan minúsculas, números y guion bajo para guardarlos sin problemas en los CSV
    public static boolean esIdValido(String id) {
        return id != null && id.matches("[a-z0-9_]+");
    }

    public String getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public Rol getRol() {
        return rol;
    }

    public boolean tieneRuta() {
        return !origen.isEmpty();
    }

    public String getOrigen() {
        return origen;
    }

    public String getDestino() {
        return destino;
    }

    public boolean esPersonal() {
        return rol == Rol.PERSONAL;
    }

    public boolean esAdmin() {
        return rol == Rol.ADMIN;
    }

    // Solo los usuarios normales ganan puntos, confirman y canjean
    public boolean ganaPuntos() {
        return rol == Rol.USUARIO;
    }

    @Override
    public boolean equals(Object otro) {
        boolean iguales;
        if (this == otro) {
            iguales = true;
        } else if (otro == null || getClass() != otro.getClass()) {
            iguales = false;
        } else {
            iguales = id.equals(((Usuario) otro).id);
        }
        return iguales;
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return nombre;
    }
}
