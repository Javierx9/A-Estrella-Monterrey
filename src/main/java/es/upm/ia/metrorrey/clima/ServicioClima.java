package es.upm.ia.metrorrey.clima;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;

/* Consulta del tiempo actual en Monterrey con la API gratuita de Open-Meteo
    (https://open-meteo.com), que no necesita clave. Esta implementacion de la
     consulta, la aprendi en la asignatura de moviles */
public class ServicioClima {

    /* Vamos a ubicarnos en el centro de monterrey para pasarle
    a la API esas coordenadas y que nos de el clima de esa zona.
    Obtenemos las coordenadas de aqui: https://www.geodatos.net/coordenadas/mexico/monterrey
     */
    public static final double LATITUD = 25.6843;
    public static final double LONGITUD = -100.3172;

    /* Como endpoint usamos /v1/forecast para indicar que queremos la info meteorologica.
    Usamos temperatue_2m para la temperatura actual, precipitation para la cantidad de
    precipitacion actual y el weather_code para saber que estado meteorologico hay.
    El ultimo param es timezone, usada para que nos devuelva la hora local de monterrey,
    ya que al inicio usamos UTC y nos daba problemas en la coordinacion de horarios
     */
    private static final String URL = "https://api.open-meteo.com/v1/forecast"
            + "?latitude=" + LATITUD + "&longitude=" + LONGITUD
            + "&current=temperature_2m,precipitation,weather_code"
            + "&timezone=America%2FMonterrey";

    private static final long VALIDEZ_CACHE_MS = 10 * 60 * 1000; // Validez de 10 mins

    private final HttpClient cliente; // Cliente HTTP para comunicarse
    private LecturaClima ultimaLectura; // Datos obtenidos
    private long instanteUltimaLectura; // Momento en que se han obtenido

    public ServicioClima() {
        cliente = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
        ultimaLectura = null;
        instanteUltimaLectura = 0;
    }


    /* Devuelve el tiempo actual: el guardado si tiene menos de 10 minutos, o uno nuevo de la API.
       Bloquea el hilo que llama mientras dura la petición. Metemos los throws para controlar las
       excepciones por si llegasen a saltar*/

    public LecturaClima consultar() throws IOException, InterruptedException {
        LecturaClima lectura = lecturaEnCache(); // Usarlo para ver si tenemos datos guardados validos
        if (lectura == null) { // No hay lectura

            /* convertimos url en URI, establecemos 10 segs max, ponemos que queremos JSON e indicamos
            que queremos hacer peticion GET para obtener los datos */
            HttpRequest peticion = HttpRequest.newBuilder(URI.create(URL)).timeout(Duration.ofSeconds(10))
                    .header("Accept", "application/json").GET().build();

            // comunicacion con open-meteo
            HttpResponse<String> respuesta = cliente.send(peticion, HttpResponse.BodyHandlers.ofString());
            lectura = interpretar(respuesta.statusCode(), respuesta.body()); // interpretacion de datos
            guardarEnCache(lectura);
        }
        return lectura;
    }

    /* A partir de aqui, en algunos metodos usamos synchronized para evitar que varios hilos accedan
    y modifiquen esos datos al mismo tiempo, evitando problemas durante la ejecucion */

    public synchronized void invalidarCache() {
        ultimaLectura = null;
    }

    private synchronized LecturaClima lecturaEnCache() {
        LecturaClima lectura = null;
        // si tengo lecturas y el tiempo de la hora actual-la ultima lectura que hizo es menor que 10 mins
        if (ultimaLectura != null && (System.currentTimeMillis() - instanteUltimaLectura) < VALIDEZ_CACHE_MS)
            lectura = ultimaLectura;

        return lectura;
    }


    private synchronized void guardarEnCache(LecturaClima lectura) {
        ultimaLectura = lectura;
        instanteUltimaLectura = System.currentTimeMillis();
    }

    /* Decidimos crear este metodo para hacer la interpretacion correcta y tener un control como en consultar,
    porque se nos iba de las manos poner el codigo en el otro metodo.
    De esta manera, separamos la obtencion de los datos de la interpretacion-
     */
    static LecturaClima interpretar(int codigoHttp, String json) {
        /* para que el codigo sea correcto ha de ser 200. Comprobamos q haya fallado o
        que en el json se indique que se ha encontrado un error */
        if (codigoHttp != 200 || json.contains("\"error\":true")) {
            String motivo = "respuesta HTTP " + codigoHttp;
            if (json.contains("\"reason\"")) {
                motivo = extraerTexto(json, "reason"); // le pasamos el json con el campo reason
            }
            throw new IllegalStateException(motivo);
        }

        // Preparamos la correcta interpretacion del codigo
        String actual = bloqueActual(json);
        double temperatura = extraerNumero(actual, "temperature_2m");
        double precipitacion = extraerNumero(actual, "precipitation");
        int codigo = (int) extraerNumero(actual, "weather_code");
        String hora = extraerTexto(actual, "time").replace('T', ' ');
        return new LecturaClima(temperatura, precipitacion, codigo, clasificar(temperatura, precipitacion, codigo), hora);
    }

    // Metodo para extraer del json los datos meteorologicos que tenemos actualmente
    private static String bloqueActual(String json) {
        int clave = json.indexOf("\"current\"");
        int apertura = json.indexOf('{', clave); // donde empiezan los datos despues de la clave current
        int cierre = json.indexOf('}', apertura); // donde acaban los datos
        if (clave < 0 || apertura < 0 || cierre < 0) { // Nos protegemos por si hay errores y no hay datos
            throw new IllegalStateException("la respuesta no contiene datos actuales");
        }
        return json.substring(apertura + 1, cierre); // Devolvemos el contenido desde despues de "{" hasta encontrar }
    }

    // Extrae un valor numérico del json y lo convierte a double
    static double extraerNumero(String texto, String campo) {
        int inicio = posicionDelValor(texto, campo);
        int fin = inicio;
        while (fin < texto.length()) {
            char c = texto.charAt(fin);
            if ((c >= '0' && c <= '9') || c == '-' || c == '.') {
                fin++;
            } else {
                break;
            }
        }
        if (fin == inicio) {
            throw new IllegalStateException("el campo " + campo + " no es un número");
        }

        return Double.parseDouble(texto.substring(inicio, fin)); // Pasamos el string a double
    }

    /* Extrae el texto y lo devuelve sin comillas. Lo necesito para obtener los valores
    que son cadenas de texto, usandolo para obtener la hora y el motivo de un error */
    static String extraerTexto(String texto, String campo) {
        int inicio = texto.indexOf('"', posicionDelValor(texto, campo));
        int fin = texto.indexOf('"', inicio + 1);
        if (inicio < 0 || fin < 0) {
            throw new IllegalStateException("el campo " + campo + " no es un texto");
        }
        return texto.substring(inicio + 1, fin);
    }

    /* Metodo para localizar donde empieza el valor de un campo */
    private static int posicionDelValor(String texto, String campo) {
        int posicion = texto.indexOf("\"" + campo + "\""); // Buscamos el campo pasado y devolvemos su posicion
        if (posicion < 0) {
            throw new IllegalStateException("falta el campo " + campo);
        }
        int i = texto.indexOf(':', posicion) + 1; // Dos puntos que separan el nombre del valor
        while (i < texto.length() && texto.charAt(i) == ' ') {
            i++;
        }
        return i;
    }

    /* Metodo para decidir que condicion meteorológica tiene Monterrey a partir de los datos
    que hemos obtenido de la API. Dentro de Open-Meteo vimos que se usaban los codigos WMO para
    identificar las condiciones: https://open-meteo.com/en/docs. Aqui unimos aquellos que nos
    interesaban: 51-67 llovizna y lluvia, 80-82 chubascos, 95-99 tormenta. Ademas, hemos considerado que
    los codigos de precipitacion>=0.2 y temperatura>=35 son suficientes para determinar las respectivas
    condiciones del clima apuntadas*/
    public static CondicionClima clasificar(double temperaturaC, double precipitacionMm, int codigoTiempo) {
        boolean codigoLluvia = (codigoTiempo >= 51 && codigoTiempo <= 67) || (codigoTiempo >= 80 && codigoTiempo <= 82);
        CondicionClima condicion;
        if (codigoTiempo >= 95 && codigoTiempo <= 99) {
            condicion = CondicionClima.TORMENTA;
        } else if (codigoLluvia || precipitacionMm >= 0.2) { //
            condicion = CondicionClima.LLUVIA;
        } else if (temperaturaC >= 35) {
            condicion = CondicionClima.CALOR_EXTREMO;
        } else {
            condicion = CondicionClima.DESPEJADO;
        }
        return condicion;
    }

    /* Errores de la API simplificados para que se entiendan, ya que no entendiamos
    ciertos errores que nos estaba devolviendo */
    public static String explicarError(Exception error) {
        String mensaje;
        if (error instanceof HttpTimeoutException) {
            mensaje = "la API no respondió a tiempo";
        } else if (error instanceof ConnectException) {
            mensaje = "no hay conexión a internet";
        } else if (error.getMessage() == null) {
            mensaje = "Se ha producido un error inesperado";
        } else {
            mensaje = error.getMessage();
        }
        return mensaje;
    }
}
