package es.upm.ia.metrorrey.datos;

import es.upm.ia.metrorrey.incidencias.Incidencia;
import es.upm.ia.metrorrey.incidencias.Reporte;
import es.upm.ia.metrorrey.incidencias.TipoIncidencia;
import es.upm.ia.metrorrey.modelo.Red;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class SesionIncidenciasTest {
    @TempDir Path carpeta;

    @Test
    void unaCargaFallidaNoPermitePerderLasFilasValidas() throws IOException {
        Red red = CargadorRed.cargarDesdeRecursos();
        Path fichero = carpeta.resolve("incidencias.csv");
        String original = "tipo,linea,estacion,estacion2,segundos,descripcion\n"
                + "TRAMO_CORTADO,L1,talleres,san_bernabe,0,Corte\n"
                + "DESCONOCIDO,,central,,0,Error\n";
        Files.writeString(fichero, original);
        SesionIncidencias sesion = new SesionIncidencias(fichero, red);
        assertThrows(IOException.class, sesion::cargar);
        assertThrows(IOException.class, () -> sesion.guardar(List.of()));
        assertEquals(original, Files.readString(fichero));
    }

    @Test
    void dosInstanciasNoPuedenSobrescribirseSinRecargar() throws IOException {
        Red red = CargadorRed.cargarDesdeRecursos();
        Path fichero = carpeta.resolve("incidencias.csv");
        SesionIncidencias a = new SesionIncidencias(fichero, red);
        SesionIncidencias b = new SesionIncidencias(fichero, red);
        a.cargar(); b.cargar();
        List<Reporte> corte = List.of(RepositorioIncidenciasTest.confirmada(
                Incidencia.enTramo(TipoIncidencia.TRAMO_CORTADO, red.getTramos().get(0), 0, "Corte")));
        a.guardar(corte);
        assertThrows(IOException.class, () -> b.guardar(List.of()));
        assertEquals(corte, RepositorioIncidencias.cargar(fichero, red));
        assertEquals(corte, b.cargar());
        b.guardar(List.of());
        assertTrue(RepositorioIncidencias.cargar(fichero, red).isEmpty());
    }

    @Test
    void unFalloDeRenombradoConservaElDestinoYEliminaElTemporal() throws IOException {
        Path destino = carpeta.resolve("directorio");
        Files.createDirectory(destino);
        Files.writeString(destino.resolve("conservar.txt"), "original");
        assertThrows(IOException.class, () -> RepositorioIncidencias.guardar(destino, List.of()));
        assertEquals("original", Files.readString(destino.resolve("conservar.txt")));
        try (java.nio.file.DirectoryStream<Path> archivos = Files.newDirectoryStream(carpeta)) {
            int numero = 0;
            for (Path archivo : archivos) {
                numero++;
            }
            assertEquals(1, numero);
        }
    }

    @Test
    void validaLosTramosTambienAntesDeGuardar() throws IOException {
        Red red = CargadorRed.cargarDesdeRecursos();
        Path fichero = carpeta.resolve("incidencias.csv");
        SesionIncidencias sesion = new SesionIncidencias(fichero, red);
        sesion.cargar();
        Incidencia imposible = new Incidencia(TipoIncidencia.TRAMO_CORTADO,
                es.upm.ia.metrorrey.modelo.Linea.L2, red.getEstacion("mitras"), red.getEstacion("regina"), 0, "");
        assertThrows(IllegalArgumentException.class, () -> sesion.guardar(List.of(RepositorioIncidenciasTest.confirmada(imposible))));
        assertFalse(Files.exists(fichero));
    }
}
