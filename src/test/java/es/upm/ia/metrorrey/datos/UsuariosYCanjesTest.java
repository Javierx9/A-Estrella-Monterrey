package es.upm.ia.metrorrey.datos;

import es.upm.ia.metrorrey.incidencias.Canje;
import es.upm.ia.metrorrey.incidencias.CanjePuntos;
import es.upm.ia.metrorrey.incidencias.Rol;
import es.upm.ia.metrorrey.incidencias.Usuario;
import es.upm.ia.metrorrey.modelo.Red;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UsuariosYCanjesTest {

    @Test
    void hay5UsuariosUnPersonalDeEstacionYUnAdministrador() throws IOException {
        List<Usuario> usuarios = CargadorUsuarios.cargarDesdeRecursos();
        assertEquals(7, usuarios.size());
        int normales = 0;
        int personal = 0;
        int admin = 0;
        for (Usuario u : usuarios) {
            if (u.ganaPuntos()) {
                normales++;
            } else if (u.esPersonal()) {
                personal++;
            } else if (u.esAdmin()) {
                admin++;
            }
        }
        assertEquals(5, normales);
        assertEquals(1, personal);
        assertEquals(1, admin);
    }

    @Test
    void diegoEsElAdministradorSantiElPersonalYLosUsuariosTienenRutaEnLaRed() throws IOException {
        List<Usuario> usuarios = CargadorUsuarios.cargarDesdeRecursos();
        Red red = CargadorRed.cargarDesdeRecursos();
        CargadorUsuarios.validarRutas(usuarios, red); // no lanza: todas las estaciones existen
        for (Usuario u : usuarios) {
            if (u.getId().equals("diego")) {
                assertEquals(Rol.ADMIN, u.getRol());
            } else if (u.getId().equals("santi")) {
                assertEquals(Rol.PERSONAL, u.getRol());
            } else {
                assertEquals(Rol.USUARIO, u.getRol());
                assertTrue(u.tieneRuta(), u.getNombre() + " debe tener ruta habitual");
            }
        }
    }

    @Test
    void unaRutaIncompletaOConUnaEstacionQueNoExisteSeRechaza() throws IOException {
        String incompleta = "id,nombre,rol,origen,destino\nana,Ana,usuario,mitras,\n"
                + "santi,Santi,personal,,\ndiego,Diego,admin,,\n";
        assertThrows(IOException.class, () -> CargadorUsuarios.cargar(new BufferedReader(new StringReader(incompleta))));
        List<Usuario> inventada = List.of(new Usuario("ana", "Ana", Rol.USUARIO, "mitras", "atlantis"));
        assertThrows(IllegalArgumentException.class,
                () -> CargadorUsuarios.validarRutas(inventada, CargadorRed.cargarDesdeRecursos()));
    }

    @Test
    void seRechazanIdsRepetidosYRolesDesconocidos() {
        String[] ficheros = {
            "id,nombre,rol\nana,Ana,usuario\nana,Otra Ana,usuario\npersonal,Personal,personal\nadmin,Admin,admin\n",
            "id,nombre,rol\nana,Ana,jefa\npersonal,Personal,personal\nadmin,Admin,admin\n",
            "id,nombre,rol\nana,Ana,usuario\npersonal,Personal,personal\n"
        };
        for (String contenido : ficheros) {
            assertThrows(IOException.class, () -> CargadorUsuarios.cargar(new BufferedReader(new StringReader(contenido))));
        }
    }

    @Test
    void losCanjesSeAnadenSinPerderLosAnteriores(@TempDir Path carpeta) throws IOException {
        Path fichero = carpeta.resolve("canjes.csv");
        assertTrue(RepositorioCanjes.cargar(fichero).isEmpty());
        Canje primero = new Canje("ana", CanjePuntos.BONO_10_VIAJES, "2026-11-20");
        Canje segundo = new Canje("luis", CanjePuntos.BONO_1_MES, "2026-11-25");
        RepositorioCanjes.anadir(fichero, primero);
        List<Canje> todos = RepositorioCanjes.anadir(fichero, segundo);
        assertEquals(List.of(primero, segundo), todos);
        assertEquals(todos, RepositorioCanjes.cargar(fichero));
    }

    @Test
    void unCanjeNoValidoNoSeCarga(@TempDir Path carpeta) throws IOException {
        Path fichero = carpeta.resolve("canjes.csv");
        Files.writeString(fichero, "usuario,canje,fecha\nana,BONO_ANUAL,2026-11-20\n");
        assertThrows(IOException.class, () -> RepositorioCanjes.cargar(fichero));
    }
}
