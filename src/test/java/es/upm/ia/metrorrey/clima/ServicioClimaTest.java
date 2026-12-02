package es.upm.ia.metrorrey.clima;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Pruebas de la lectura del JSON de Open-Meteo y de la clasificación del clima.
 *
 * <p>La lectura se hace a mano y supone que la API devuelve JSON compacto, con el objeto current
 * sin objetos dentro y con todos sus campos (time incluido). Si la respuesta no se puede leer,
 * se lanza una excepción y la ventana usa "Despejado".
 */
class ServicioClimaTest {

    @Test
    void interpretaLaRespuestaDeOpenMeteo() {
        String json = "{\"latitude\":25.67,\"longitude\":-100.31,"
                + "\"current_units\":{\"time\":\"iso8601\",\"interval\":\"seconds\",\"temperature_2m\":\"°C\","
                + "\"precipitation\":\"mm\",\"weather_code\":\"wmo code\"},"
                + "\"current\":{\"time\":\"2026-11-05T10:15\",\"interval\":900,\"temperature_2m\":24.3,"
                + "\"precipitation\":0.00,\"weather_code\":3}}";
        LecturaClima lectura = ServicioClima.interpretar(200, json);
        assertEquals(24.3, lectura.getTemperaturaC(), 1e-9);
        assertEquals(0.0, lectura.getPrecipitacionMm(), 1e-9);
        assertEquals(3, lectura.getCodigoTiempo());
        assertEquals(CondicionClima.DESPEJADO, lectura.getCondicion());
        assertEquals("2026-11-05 10:15", lectura.getHora());
    }

    @Test
    void admiteEspaciosEnElJson() {
        String json = "{\"current\": {\"time\": \"2026-11-05T10:15\", \"temperature_2m\": -2.5, "
                + "\"precipitation\": 1.2, \"weather_code\": 61}}";
        LecturaClima lectura = ServicioClima.interpretar(200, json);
        assertEquals(-2.5, lectura.getTemperaturaC(), 1e-9);
        assertEquals(CondicionClima.LLUVIA, lectura.getCondicion());
    }

    @Test
    void unErrorDeLaApiSeExplica() {
        String json = "{\"error\":true,\"reason\":\"Daily API request limit exceeded. Please try again tomorrow.\"}";
        comprobarError(429, json, "Daily API request limit exceeded. Please try again tomorrow.");
    }

    @Test
    void unErrorSinMotivoMuestraElCodigoHttp() {
        comprobarError(500, "<html>Error interno</html>", "respuesta HTTP 500");
    }

    @Test
    void sinDatosActualesDaUnError() {
        comprobarError(200, "{\"latitude\":25.67,\"longitude\":-100.31}", "la respuesta no contiene datos actuales");
    }

    @Test
    void siFaltaUnCampoSeIndicaCual() {
        String json = "{\"current\":{\"time\":\"2026-11-05T10:15\",\"temperature_2m\":20,\"weather_code\":0}}";
        comprobarError(200, json, "falta el campo precipitation");
    }

    @Test
    void unValorNuloNoSeLeeComoNumero() {
        String json = "{\"current\":{\"time\":\"2026-11-05T10:15\",\"temperature_2m\":20,"
                + "\"precipitation\":null,\"weather_code\":0}}";
        comprobarError(200, json, "el campo precipitation no es un número");
    }

    @Test
    void clasificaLasCondiciones() {
        assertEquals(CondicionClima.TORMENTA, ServicioClima.clasificar(25, 5, 95));
        assertEquals(CondicionClima.LLUVIA, ServicioClima.clasificar(25, 0, 61));
        assertEquals(CondicionClima.LLUVIA, ServicioClima.clasificar(25, 1.2, 3));
        assertEquals(CondicionClima.CALOR_EXTREMO, ServicioClima.clasificar(38, 0, 0));
        assertEquals(CondicionClima.DESPEJADO, ServicioClima.clasificar(22, 0, 1));
    }

    /** Límites elegidos por el grupo: llueve desde 0,2 mm y hay calor extremo desde 35 ºC. */
    @Test
    void limitesDeLluviaYCalor() {
        assertEquals(CondicionClima.DESPEJADO, ServicioClima.clasificar(25, 0.19, 3));
        assertEquals(CondicionClima.LLUVIA, ServicioClima.clasificar(25, 0.2, 3));
        assertEquals(CondicionClima.DESPEJADO, ServicioClima.clasificar(34.9, 0, 0));
        assertEquals(CondicionClima.CALOR_EXTREMO, ServicioClima.clasificar(35, 0, 0));
    }

    private static void comprobarError(int codigoHttp, String json, String mensajeEsperado) {
        try {
            ServicioClima.interpretar(codigoHttp, json);
            fail("Se esperaba un error: " + mensajeEsperado);
        } catch (IllegalStateException error) {
            assertTrue(error.getMessage().contains(mensajeEsperado), error.getMessage());
        }
    }
}
