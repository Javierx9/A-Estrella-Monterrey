package es.upm.ia.metrorrey.interfaz;

import es.upm.ia.metrorrey.clima.CondicionClima;

/*
 * Opciones del desplegable del clima.
 * AUTOMATICO consulta la API de Open-Meteo; el resto fuerzan un clima elegido a mano
 * (útil para la demo, para enseñar cómo cambia la ruta con lluvia o tormenta).
 */
public enum OpcionClima {
    AUTOMATICO("Automático (Open-Meteo)", null), // null = no hay clima fijo, se pide a la API
    DESPEJADO("Despejado", CondicionClima.DESPEJADO),
    LLUVIA("Lluvia", CondicionClima.LLUVIA),
    TORMENTA("Tormenta", CondicionClima.TORMENTA),
    CALOR_EXTREMO("Calor extremo", CondicionClima.CALOR_EXTREMO);

    private final String etiqueta;          // texto que se ve en el desplegable
    private final CondicionClima condicion; // clima que se usa para calcular costes

    OpcionClima(String etiqueta, CondicionClima condicion) {
        this.etiqueta = etiqueta;
        this.condicion = condicion;
    }

    public boolean esAutomatica() {
        return condicion == null;
    }

    // Solo tiene sentido llamarlo si la opción no es AUTOMATICO
    public CondicionClima getCondicion() {
        return condicion;
    }

    // El ComboBox usa toString() para saber qué texto mostrar
    @Override
    public String toString() {
        return etiqueta;
    }
}