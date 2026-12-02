package es.upm.ia.metrorrey.datos;

import es.upm.ia.metrorrey.incidencias.Rol;
import es.upm.ia.metrorrey.incidencias.Usuario;
import es.upm.ia.metrorrey.modelo.Red;

import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Lee las cuentas del sistema de puntos desde el CSV de usuarios.
 * Cada fila contiene id, nombre, rol y, opcionalmente, la ruta habitual.
 */
public final class CargadorUsuarios {

    public static final String RUTA_USUARIOS = "/datos/usuarios.csv";

    private CargadorUsuarios() {
    }

    // Cargamos el fichero de usuarios que viene con los recursos del proyecto.
    public static List<Usuario> cargarDesdeRecursos() throws IOException {
        InputStream entrada = CargadorUsuarios.class.getResourceAsStream(RUTA_USUARIOS);
        if (entrada == null) {
            throw new FileNotFoundException("No se encuentra el fichero de datos " + RUTA_USUARIOS);
        }
        try (BufferedReader lector = new BufferedReader(new InputStreamReader(entrada, StandardCharsets.UTF_8))) {
            return cargar(lector);
        }
    }


	/** Carga los usuarios y comprueba que estén los tipos de cuenta necesarios.
     * @throws IOException si una fila no es válida, hay ids repetidos o falta algún papel.
     */
    public static List<Usuario> cargar(BufferedReader lector) throws IOException {
        List<Usuario> usuarios = new ArrayList<Usuario>();
        boolean hayPersonal = false;
        boolean hayUsuarios = false;
        boolean hayAdmin = false;
        for (Csv.Fila f : Csv.leer(lector)) {
            Usuario usuario;
            try {
                usuario = new Usuario(f.get("id"), f.get("nombre"), Rol.desdeTexto(f.get("rol")),
                        f.opcional("origen"), f.opcional("destino"));
            } catch (IllegalArgumentException e) {
                throw new IOException("Línea " + f.getNumeroLinea() + ": " + e.getMessage(), e);
            }
            if (usuarios.contains(usuario)) {
                throw new IOException("Línea " + f.getNumeroLinea() + ": id de usuario repetido '" + usuario.getId() + "'");
            }
            usuarios.add(usuario);
                    // Vamos marcando qué tipos de cuenta aparecen en el fichero.
            hayPersonal = hayPersonal || usuario.esPersonal();
            hayAdmin = hayAdmin || usuario.esAdmin();
            hayUsuarios = hayUsuarios || usuario.ganaPuntos();
        }
        if (!hayPersonal || !hayUsuarios || !hayAdmin) {
            throw new IOException("Hace falta al menos un usuario, un personal de la estación y un administrador");
        }
        return usuarios;
    }

	/** Comprueba que las rutas habituales usan estaciones que existen en la red.
     * @throws IllegalArgumentException con el usuario y la estación que no existe.
     */
    public static void validarRutas(List<Usuario> usuarios, Red red) {
        for (Usuario u : usuarios) {
            if (u.tieneRuta() && (!red.existeEstacion(u.getOrigen()) || !red.existeEstacion(u.getDestino()))) {
                throw new IllegalArgumentException("La ruta habitual de " + u.getNombre() + " usa una estación que no "
                        + "existe: " + u.getOrigen() + " → " + u.getDestino());
            }
        }
    }
}
