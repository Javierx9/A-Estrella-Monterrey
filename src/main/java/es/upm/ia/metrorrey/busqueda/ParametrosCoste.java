package es.upm.ia.metrorrey.busqueda;

import es.upm.ia.metrorrey.clima.CondicionClima;

/*
 * Ajustes del modelo para traducir una condición meteorológica a costes. En modo
 * automático Open-Meteo aporta la lectura del tiempo. Los factores y segundos de esta
 * clase son supuestos del grupo sobre el efecto de la lluvia, la tormenta y el calor.
 *
 * La lluvia y la tormenta aumentan el tiempo de los tramos en superficie. Para los
 * transbordos al aire libre también se contempla el calor extremo. Los factores son
 * como mínimo 1 y los extras son no negativos, así que estos ajustes conservan la
 * consistencia de una heurística que ya era consistente con los costes base.
 */
public final class ParametrosCoste {

    private ParametrosCoste() {
    }

    // Factor sin unidades sobre el tiempo base. 1,10 añade un 10 % y 1,25 añade un 25 %.
    public static double factorTramoEnSuperficie(CondicionClima clima) {
        double factor;
        switch (clima) {
            case LLUVIA:
                factor = 1.10;
                break;
            case TORMENTA:
                factor = 1.25;
                break;
            default: // DESPEJADO y CALOR_EXTREMO
                factor = 1.0;
                break;
        }
        return factor;
    }

    // Segundos fijos por transbordo. Con lluvia, tormenta o calor extremo, el recorrido adaptado suma más.
    public static int extraTransbordoAlAireLibre(CondicionClima clima, boolean movilidadReducida) {
        int normal;
        int adaptado;
        switch (clima) {
            case LLUVIA:
                normal = 60;
                adaptado = 120;
                break;
            case TORMENTA:
                normal = 120;
                adaptado = 240;
                break;
            case CALOR_EXTREMO:
                normal = 30;
                adaptado = 90;
                break;
            default: // DESPEJADO
                normal = 0;
                adaptado = 0;
                break;
        }
        int extra;
        if (movilidadReducida) {
            extra = adaptado;
        } else {
            extra = normal;
        }
        return extra;
    }

    // La interfaz muestra los factores como porcentajes y los extras de transbordo en segundos.
    public static String descripcion(CondicionClima clima, boolean movilidadReducida) {
        double factor = factorTramoEnSuperficie(clima);
        int extra = extraTransbordoAlAireLibre(clima, movilidadReducida);
        String texto;
        if (factor == 1.0 && extra == 0) {
            texto = "sin efecto en los tiempos";
        } else if (factor == 1.0) {
            texto = "transbordos al aire libre +" + extra + " s";
        } else {
            texto = "tramos en superficie +" + Math.round((factor - 1) * 100) + " %, transbordos al aire libre +" + extra + " s";
        }
        return texto;
    }
}
