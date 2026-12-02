package es.upm.ia.metrorrey.incidencias;

import es.upm.ia.metrorrey.busqueda.AEstrella;
import es.upm.ia.metrorrey.busqueda.Contexto;
import es.upm.ia.metrorrey.busqueda.HeuristicaTiempoMinimo;
import es.upm.ia.metrorrey.clima.CondicionClima;
import es.upm.ia.metrorrey.datos.CargadorRed;
import es.upm.ia.metrorrey.modelo.Arista;
import es.upm.ia.metrorrey.modelo.Red;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/** Una prueba por cada regla del sistema de reportes y puntos. */
class SistemaPuntosTest {

    private static final Usuario ANA = new Usuario("ana", "Ana", Rol.USUARIO);
    private static final Usuario LUIS = new Usuario("luis", "Luis", Rol.USUARIO);
    private static final Usuario MARTA = new Usuario("marta", "Marta", Rol.USUARIO);
    private static final Usuario PERSONAL = new Usuario("personal", "Personal de estación", Rol.PERSONAL);
    private static final Usuario ADMIN = new Usuario("admin", "Administrador", Rol.ADMIN);
    private static final List<Canje> SIN_CANJES = new ArrayList<Canje>();

    private static Red red;
    private static Incidencia ascensor;
    private static Incidencia corte;

    @BeforeAll
    static void preparar() throws IOException {
        red = CargadorRed.cargarDesdeRecursos();
        ascensor = Incidencia.enEstacion(TipoIncidencia.ASCENSOR_AVERIADO, red.getEstacion("cuauhtemoc"), 0, "");
        corte = Incidencia.enTramo(TipoIncidencia.TRAMO_CORTADO, red.getTramos().get(0), 0, "Obras");
    }

    private static List<Reporte> reportadoPorAna() {
        return SistemaPuntos.reportar(new ArrayList<Reporte>(), ascensor, ANA);
    }

    /** Flujo completo: el admin pide la comprobación y el personal responde. */
    private static List<Reporte> comprobado(List<Reporte> reportes, int indice, boolean encontrada) {
        List<Reporte> pedida = SistemaPuntos.pedirComprobacion(reportes, indice, ADMIN);
        assertEquals(Comprobacion.PEDIDA, pedida.get(indice).getComprobacion());
        return SistemaPuntos.responderComprobacion(pedida, indice, PERSONAL, encontrada);
    }

    private static int saldo(Usuario u, List<Reporte> reportes) {
        return SistemaPuntos.saldo(u, reportes, SIN_CANJES);
    }

    @Test
    void unReporteNuevoQuedaPendienteYNoCambiaLasRutas() {
        List<Reporte> reportes = reportadoPorAna();
        assertEquals(EstadoReporte.PENDIENTE, reportes.get(0).getEstado());
        assertTrue(SistemaPuntos.incidenciasQueAfectanALaRuta(reportes).isEmpty());
        assertEquals(0, saldo(ANA, reportes));
    }

    @Test
    void hacenFaltaDosConfirmacionesSiElAutorNoEsFiable() {
        List<Reporte> reportes = SistemaPuntos.confirmar(reportadoPorAna(), 0, LUIS);
        assertEquals(EstadoReporte.PENDIENTE, reportes.get(0).getEstado());
        assertEquals(0, saldo(LUIS, reportes)); // los puntos llegan cuando queda confirmada
        reportes = SistemaPuntos.confirmar(reportes, 0, MARTA);
        assertEquals(EstadoReporte.CONFIRMADA, reportes.get(0).getEstado());
        assertEquals(10, saldo(ANA, reportes));
        assertEquals(5, saldo(LUIS, reportes));
        assertEquals(5, saldo(MARTA, reportes));
        assertEquals(List.of(ascensor), SistemaPuntos.incidenciasQueAfectanALaRuta(reportes));
    }

    @Test
    void noSePuedeConfirmarElPropioReporteNiDosVeces() {
        List<Reporte> reportes = SistemaPuntos.confirmar(reportadoPorAna(), 0, LUIS);
        rechaza(reportes, ANA, "confirmar");
        rechaza(reportes, LUIS, "confirmar");
    }

    @Test
    void reportarUnaIncidenciaAbiertaCuentaComoConfirmacion() {
        Incidencia mismaConOtraDescripcion = Incidencia.enEstacion(TipoIncidencia.ASCENSOR_AVERIADO,
                red.getEstacion("cuauhtemoc"), 0, "No funciona el del andén");
        List<Reporte> reportes = SistemaPuntos.reportar(reportadoPorAna(), mismaConOtraDescripcion, LUIS);
        assertEquals(1, reportes.size());
        assertEquals(List.of("luis"), reportes.get(0).getConfirmaciones());
        try {
            SistemaPuntos.reportar(reportes, ascensor, ANA);
            fail("Ana ya la había reportado");
        } catch (IllegalArgumentException e) {
            assertTrue(e.getMessage().contains("ya la habías"), e.getMessage());
        }
    }

    @Test
    void unTramoEsLaMismaIncidenciaEnLosDosSentidos() {
        Arista tramo = red.getTramos().get(0);
        Incidencia alReves = Incidencia.enTramo(TipoIncidencia.TRAMO_CORTADO, tramo.inversa(), 0, "");
        assertTrue(SistemaPuntos.esLaMismaIncidencia(corte, alReves));
        Incidencia retraso = Incidencia.enTramo(TipoIncidencia.RETRASO_TRAMO, tramo, 60, "");
        assertFalse(SistemaPuntos.esLaMismaIncidencia(corte, retraso));
    }

    @Test
    void laResueltaDaTresPuntosUnaSolaVezYDejaDeAfectar() {
        List<Reporte> reportes = SistemaPuntos.confirmar(SistemaPuntos.confirmar(reportadoPorAna(), 0, LUIS), 0, MARTA);
        reportes = SistemaPuntos.marcarResuelta(comprobado(reportes, 0, true), 0, ADMIN);
        assertEquals(EstadoReporte.RESUELTA, reportes.get(0).getEstado());
        assertEquals(13, saldo(ANA, reportes));
        assertTrue(SistemaPuntos.incidenciasQueAfectanALaRuta(reportes).isEmpty());
        try {
            SistemaPuntos.marcarResuelta(reportes, 0, ADMIN);
            fail("Una incidencia resuelta no se puede volver a resolver");
        } catch (IllegalArgumentException e) {
            assertEquals(13, saldo(ANA, reportes));
        }
    }

    @Test
    void decirQueYaNoEstaNoPenaliza() {
        List<Reporte> reportes = SistemaPuntos.contradecir(reportadoPorAna(), 0, LUIS);
        assertEquals(EstadoReporte.PENDIENTE, reportes.get(0).getEstado());
        assertEquals(List.of("luis"), reportes.get(0).getContradicciones());
        assertEquals(0, saldo(ANA, reportes));
    }

    @Test
    void soloElAdminDaUnReportePorFalsoSiElPersonalNoLoEncuentra() {
        List<Reporte> reportes = SistemaPuntos.confirmar(reportadoPorAna(), 0, MARTA);
        assertFalse(SistemaPuntos.puedeMarcarFalsa(reportes.get(0), LUIS));
        assertFalse(SistemaPuntos.puedeMarcarFalsa(reportes.get(0), ADMIN)); // sin comprobación no se decide
        reportes = SistemaPuntos.marcarFalsa(comprobado(reportes, 0, false), 0, ADMIN);
        assertEquals(EstadoReporte.FALSA, reportes.get(0).getEstado());
        assertEquals(-15, saldo(ANA, reportes));
        assertEquals(0, saldo(MARTA, reportes)); // confirmar un reporte falso no da puntos
    }

    @Test
    void elAdminDecideSegunLaComprobacionOLaVuelveAPedir() {
        List<Reporte> encontrada = comprobado(reportadoPorAna(), 0, true);
        assertFalse(SistemaPuntos.puedeMarcarFalsa(encontrada.get(0), ADMIN));
        assertTrue(SistemaPuntos.puedeMarcarResuelta(encontrada.get(0), ADMIN));
        List<Reporte> noEncontrada = comprobado(reportadoPorAna(), 0, false);
        assertFalse(SistemaPuntos.puedeMarcarResuelta(noEncontrada.get(0), ADMIN));
        // Si duda del resultado, el admin puede volver a pedir la comprobación
        List<Reporte> otraVez = SistemaPuntos.pedirComprobacion(noEncontrada, 0, ADMIN);
        assertEquals(Comprobacion.PEDIDA, otraVez.get(0).getComprobacion());
        assertFalse(SistemaPuntos.puedePedirComprobacion(otraVez.get(0), ADMIN)); // ya está pedida
    }

    @Test
    void cadaPapelSoloHaceSuParteDeLaComprobacion() {
        List<Reporte> reportes = reportadoPorAna();
        assertFalse(SistemaPuntos.puedePedirComprobacion(reportes.get(0), LUIS));
        assertFalse(SistemaPuntos.puedePedirComprobacion(reportes.get(0), PERSONAL));
        assertFalse(SistemaPuntos.puedeResponderComprobacion(reportes.get(0), PERSONAL)); // nadie la ha pedido
        List<Reporte> pedida = SistemaPuntos.pedirComprobacion(reportes, 0, ADMIN);
        assertFalse(SistemaPuntos.puedeResponderComprobacion(pedida.get(0), ADMIN));
        assertFalse(SistemaPuntos.puedeResponderComprobacion(pedida.get(0), LUIS));
        assertTrue(SistemaPuntos.puedeResponderComprobacion(pedida.get(0), PERSONAL));
    }

    /** ¿Encuentra A* una ruta de Talleres a San Bernabé con las incidencias que afectan a las rutas? */
    private static boolean hayRutaTalleresSanBernabe(List<Reporte> reportes) {
        Contexto contexto = new Contexto(false, CondicionClima.DESPEJADO,
                SistemaPuntos.incidenciasQueAfectanALaRuta(reportes), 0);
        return new AEstrella(red).buscar(red.getEstacion("talleres"), red.getEstacion("san_bernabe"), contexto,
                new HeuristicaTiempoMinimo(red.getVelocidadMaximaMs())).hayRuta();
    }

    /**
     * Caso de la duda: un reporte pendiente (nadie lo ha confirmado) que el personal comprueba.
     * Al comprobarlo pasa a confirmado y A* lo tiene en cuenta hasta que el administrador lo da por
     * resuelto. "Comprobada" no es "resuelta".
     */
    @Test
    void unaPendienteComprobadaPorElPersonalCuentaParaAEstrellaHastaQueSeResuelve() {
        // Corte del único tramo que sale de Talleres (L1 Talleres - San Bernabé)
        List<Reporte> reportes = SistemaPuntos.reportar(new ArrayList<Reporte>(), corte, ANA);
        assertTrue(hayRutaTalleresSanBernabe(reportes)); // pendiente: A* todavía no lo usa

        reportes = comprobado(reportes, 0, true);
        assertEquals(EstadoReporte.CONFIRMADA, reportes.get(0).getEstado());
        assertFalse(hayRutaTalleresSanBernabe(reportes)); // comprobado: A* ya no puede usar el tramo
        assertEquals(10, saldo(ANA, reportes));

        reportes = SistemaPuntos.marcarResuelta(reportes, 0, ADMIN);
        assertTrue(hayRutaTalleresSanBernabe(reportes)); // arreglado: el tramo vuelve a estar disponible
        assertEquals(13, saldo(ANA, reportes));
    }

    @Test
    void unaIncidenciaConfirmadaSigueAfectandoMientrasSeComprueba() {
        List<Reporte> reportes = SistemaPuntos.confirmar(SistemaPuntos.confirmar(reportadoPorAna(), 0, LUIS), 0, MARTA);
        reportes = SistemaPuntos.pedirComprobacion(reportes, 0, ADMIN);
        assertEquals(List.of(ascensor), SistemaPuntos.incidenciasQueAfectanALaRuta(reportes));
        assertEquals(10, saldo(ANA, reportes));
    }

    @Test
    void unUsuarioFiableNecesitaUnaSolaConfirmacion() {
        List<Reporte> reportes = new ArrayList<Reporte>();
        for (int i = 0; i < 4; i++) {
            reportes.add(new Reporte(corte, "ana", EstadoReporte.RESUELTA, new ArrayList<String>(), new ArrayList<String>()));
        }
        reportes.add(new Reporte(corte, "ana", EstadoReporte.FALSA, new ArrayList<String>(), new ArrayList<String>()));
        assertTrue(SistemaPuntos.esFiable("ana", reportes)); // 4 de 5 = 80 %
        assertEquals(1, SistemaPuntos.confirmacionesNecesarias("ana", reportes));

        List<Reporte> conNuevo = SistemaPuntos.reportar(reportes, ascensor, ANA);
        conNuevo = SistemaPuntos.confirmar(conNuevo, conNuevo.size() - 1, LUIS);
        assertEquals(EstadoReporte.CONFIRMADA, conNuevo.get(conNuevo.size() - 1).getEstado());

        reportes.add(new Reporte(corte, "ana", EstadoReporte.FALSA, new ArrayList<String>(), new ArrayList<String>()));
        assertFalse(SistemaPuntos.esFiable("ana", reportes)); // 4 de 6 = 67 %
        assertFalse(SistemaPuntos.esFiable("luis", reportes)); // sin reportes comprobados
    }

    @Test
    void elPersonalYElAdminRegistranIncidenciasConfirmadasYNoGananPuntos() {
        List<Reporte> reportes = SistemaPuntos.reportar(new ArrayList<Reporte>(), corte, PERSONAL);
        assertEquals(EstadoReporte.CONFIRMADA, reportes.get(0).getEstado());
        assertEquals(0, saldo(PERSONAL, reportes));
        assertFalse(SistemaPuntos.puedeConfirmar(reportes.get(0), PERSONAL));
        assertFalse(SistemaPuntos.puedeConfirmar(reportes.get(0), ADMIN));
        assertFalse(SistemaPuntos.puedeCanjear(ADMIN, CanjePuntos.BONO_10_VIAJES, reportes, SIN_CANJES));
        // Si el administrador reporta una que estaba pendiente, queda confirmada
        List<Reporte> pendiente = SistemaPuntos.reportar(reportadoPorAna(), ascensor, ADMIN);
        assertEquals(EstadoReporte.CONFIRMADA, pendiente.get(0).getEstado());
        assertEquals(10, saldo(ANA, pendiente));
    }

    @Test
    void soloElAutorRetiraSuReportePendiente() {
        List<Reporte> reportes = reportadoPorAna();
        assertFalse(SistemaPuntos.puedeRetirar(reportes.get(0), LUIS));
        assertTrue(SistemaPuntos.retirar(reportes, 0, ANA).isEmpty());
    }

    @Test
    void canjearNecesitaSaldoYElSaldoPuedeSerNegativo() {
        List<Reporte> falso = SistemaPuntos.marcarFalsa(comprobado(reportadoPorAna(), 0, false), 0, ADMIN);
        assertEquals(-15, saldo(ANA, falso));
        assertFalse(SistemaPuntos.puedeCanjear(ANA, CanjePuntos.BONO_10_VIAJES, falso, SIN_CANJES));

        List<Reporte> veinteReales = new ArrayList<Reporte>();
        for (int i = 0; i < 20; i++) {
            veinteReales.add(new Reporte(corte, "ana", EstadoReporte.CONFIRMADA, new ArrayList<String>(), new ArrayList<String>()));
        }
        assertEquals(200, saldo(ANA, veinteReales));
        assertFalse(SistemaPuntos.puedeCanjear(ANA, CanjePuntos.BONO_1_MES, veinteReales, SIN_CANJES));
        Canje canje = SistemaPuntos.canjear(ANA, CanjePuntos.BONO_10_VIAJES, veinteReales, SIN_CANJES, "2026-11-25");
        assertEquals(0, SistemaPuntos.saldo(ANA, veinteReales, List.of(canje)));
        try {
            SistemaPuntos.canjear(ANA, CanjePuntos.BONO_10_VIAJES, veinteReales, List.of(canje), "2026-11-25");
            fail("Ya no le quedan puntos");
        } catch (IllegalArgumentException e) {
            assertTrue(e.getMessage().contains("Saldo insuficiente"), e.getMessage());
        }
    }

    private static void rechaza(List<Reporte> reportes, Usuario usuario, String accion) {
        try {
            SistemaPuntos.confirmar(reportes, 0, usuario);
            fail(usuario.getNombre() + " no debería poder " + accion);
        } catch (IllegalArgumentException e) {
            assertTrue(e.getMessage().contains("No puedes"), e.getMessage());
        }
    }
}
