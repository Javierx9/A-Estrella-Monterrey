package es.upm.ia.metrorrey.datos;

import es.upm.ia.metrorrey.incidencias.Comprobacion;
import es.upm.ia.metrorrey.incidencias.EstadoReporte;
import es.upm.ia.metrorrey.incidencias.Incidencia;
import es.upm.ia.metrorrey.incidencias.Reporte;
import es.upm.ia.metrorrey.incidencias.TipoIncidencia;
import es.upm.ia.metrorrey.modelo.Arista;
import es.upm.ia.metrorrey.modelo.Red;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Files;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class RepositorioIncidenciasTest {

    /** Reporte confirmado y sin autor: como se leen las incidencias de un fichero antiguo. */
    static Reporte confirmada(Incidencia incidencia) {
        return new Reporte(incidencia, "", EstadoReporte.CONFIRMADA, new ArrayList<String>(), new ArrayList<String>());
    }

    static List<Reporte> confirmadas(List<Incidencia> incidencias) {
        List<Reporte> reportes = new ArrayList<Reporte>();
        for (Incidencia i : incidencias) {
            reportes.add(confirmada(i));
        }
        return reportes;
    }

    @Test
    void validaLaCabeceraInclusoSinFilasYRespetaBomYComentarios(@TempDir Path carpeta) throws IOException {
        Path fichero = carpeta.resolve("incidencias.csv");
        Red red = CargadorRed.cargarDesdeRecursos();
        Files.writeString(fichero, "tipo,linea\n");
        org.junit.jupiter.api.Assertions.assertThrows(IOException.class, () -> RepositorioIncidencias.cargar(fichero, red));
        Files.writeString(fichero, "\uFEFF# comentario\ntipo,linea,estacion,estacion2,segundos,descripcion\n");
        assertTrue(RepositorioIncidencias.cargar(fichero, red).isEmpty());
    }

    @Test
    void unTramoInexistenteNoSeCargaComoIncidenciaInofensiva(@TempDir Path carpeta) throws IOException {
        Red red = CargadorRed.cargarDesdeRecursos();
        Path fichero = carpeta.resolve("incidencias.csv");
        Files.writeString(fichero, "tipo,linea,estacion,estacion2,segundos,descripcion\n"
                + "TRAMO_CORTADO,L2,mitras,regina,0,Tramo ajeno a L2\n", StandardCharsets.UTF_8);
        try {
            RepositorioIncidencias.cargar(fichero, red);
            fail("La incidencia debe afectar a un tramo existente");
        } catch (IOException error) {
            assertTrue(error.getMessage().contains("línea 2"), error.getMessage());
            assertTrue(error.getMessage().contains("no existe"), error.getMessage());
        }
    }

    @Test
    void unaIncidenciaTambienPuedeNombrarElTramoEnSentidoInverso(@TempDir Path carpeta) throws IOException {
        Red red = CargadorRed.cargarDesdeRecursos();
        Path fichero = carpeta.resolve("incidencias.csv");
        Files.writeString(fichero, "tipo,linea,estacion,estacion2,segundos,descripcion\n"
                + "TRAMO_CORTADO,L1,san_bernabe,talleres,0,Corte\n", StandardCharsets.UTF_8);
        List<Reporte> cargadas = RepositorioIncidencias.cargar(fichero, red);
        assertEquals(1, cargadas.size());
        assertTrue(cargadas.get(0).getIncidencia().afectaTramo(red.getTramos().get(0)));
    }

    @Test
    void guardarYCargarDevuelveLasMismasIncidencias(@TempDir Path carpeta) throws IOException {
        Red red = CargadorRed.cargarDesdeRecursos();
        Arista tramo = red.getTramos().get(11); // L1 Cuauhtémoc - Del Golfo
        List<Incidencia> originales = new ArrayList<Incidencia>();
        originales.add(Incidencia.enTramo(TipoIncidencia.RETRASO_TRAMO, tramo, 300, "Avería en la vía, \"lenta\""));
        originales.add(Incidencia.enEstacion(TipoIncidencia.ASCENSOR_AVERIADO, red.getEstacion("general_i_zaragoza"), 0, ""));

        Path fichero = carpeta.resolve("incidencias.csv");
        RepositorioIncidencias.guardar(fichero, confirmadas(originales));
        assertEquals(confirmadas(originales), RepositorioIncidencias.cargar(fichero, red));
    }

    @Test
    void unaDescripcionConSaltosDeLineaSeGuardaEnUnaSolaLinea(@TempDir Path carpeta) throws IOException {
        Red red = CargadorRed.cargarDesdeRecursos();
        Incidencia i = Incidencia.enEstacion(TipoIncidencia.ESTACION_CERRADA, red.getEstacion("mitras"), 0,
                "Primera línea\nsegunda línea\r\ntercera");
        assertEquals("Primera línea segunda línea tercera", i.getDescripcion());

        List<Incidencia> lista = new ArrayList<Incidencia>();
        lista.add(i);
        Path fichero = carpeta.resolve("incidencias.csv");
        RepositorioIncidencias.guardar(fichero, confirmadas(lista));
        assertEquals(confirmadas(lista), RepositorioIncidencias.cargar(fichero, red));
    }

    @Test
    void ficheroInexistenteDaListaVacia(@TempDir Path carpeta) throws IOException {
        Red red = CargadorRed.cargarDesdeRecursos();
        assertTrue(RepositorioIncidencias.cargar(carpeta.resolve("no-existe.csv"), red).isEmpty());
    }

    @Test
    void guardaYRecuperaElEstadoElAutorYLasConfirmaciones(@TempDir Path carpeta) throws IOException {
        Red red = CargadorRed.cargarDesdeRecursos();
        Incidencia ascensor = Incidencia.enEstacion(TipoIncidencia.ASCENSOR_AVERIADO, red.getEstacion("cuauhtemoc"), 0, "");
        Incidencia corte = Incidencia.enTramo(TipoIncidencia.TRAMO_CORTADO, red.getTramos().get(0), 0, "Obras");
        List<Reporte> originales = new ArrayList<Reporte>();
        originales.add(Reporte.nuevo(ascensor, "ana").conConfirmacion("luis").conContradiccion("marta")
                .conComprobacion(Comprobacion.PEDIDA));
        originales.add(new Reporte(corte, "pablo", EstadoReporte.RESUELTA, List.of("ana", "sofia"), List.of()));

        Path fichero = carpeta.resolve("incidencias.csv");
        RepositorioIncidencias.guardar(fichero, originales);
        assertEquals(originales, RepositorioIncidencias.cargar(fichero, red));
        assertTrue(Files.readString(fichero).contains("ana|sofia"));
    }

    @Test
    void unFicheroAntiguoSeLeeConLasIncidenciasConfirmadas(@TempDir Path carpeta) throws IOException {
        Red red = CargadorRed.cargarDesdeRecursos();
        Path fichero = carpeta.resolve("incidencias.csv");
        Files.writeString(fichero, "tipo,linea,estacion,estacion2,segundos,descripcion\n"
                + "ESTACION_CERRADA,,mitras,,0,Obras\n", StandardCharsets.UTF_8);
        Reporte leido = RepositorioIncidencias.cargar(fichero, red).get(0);
        assertEquals(EstadoReporte.CONFIRMADA, leido.getEstado());
        assertEquals("", leido.getAutor());
        assertTrue(leido.afectaALaRuta());
    }

    @Test
    void unEstadoOUnUsuarioNoValidosSeRechazan(@TempDir Path carpeta) throws IOException {
        Red red = CargadorRed.cargarDesdeRecursos();
        Path fichero = carpeta.resolve("incidencias.csv");
        String cabecera = "tipo,linea,estacion,estacion2,segundos,descripcion,estado,autor,confirmaciones,contradicciones\n";
        String[] filas = {"ESTACION_CERRADA,,mitras,,0,,OLVIDADA,ana,,\n", "ESTACION_CERRADA,,mitras,,0,,PENDIENTE,ana,ana,\n",
            "ESTACION_CERRADA,,mitras,,0,,PENDIENTE,Ana López,,\n"};
        for (String fila : filas) {
            Files.writeString(fichero, cabecera + fila, StandardCharsets.UTF_8);
            org.junit.jupiter.api.Assertions.assertThrows(IOException.class, () -> RepositorioIncidencias.cargar(fichero, red));
        }
    }
}
