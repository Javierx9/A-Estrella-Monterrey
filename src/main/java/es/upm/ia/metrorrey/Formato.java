package es.upm.ia.metrorrey;

import java.util.Locale;

/** Formato de cantidades para mostrar al usuario (coma decimal, unidades en español). */
public final class Formato {

    public static final Locale ES = Locale.forLanguageTag("es-ES");

    private Formato() {
    }

    /** 754 s -> "12 min 34 s"; 600 s -> "10 min"; 45 s -> "45 s". */
    public static String duracion(double segundos) {
        long total = Math.round(segundos);
        long minutos = total / 60;
        long resto = total % 60;
        String texto;
        if (minutos == 0) {
            texto = resto + " s";
        } else if (resto == 0) {
            texto = minutos + " min";
        } else {
            texto = minutos + " min " + resto + " s";
        }
        return texto;
    }

    public static String segundos(double segundos) {
        return String.format(ES, "%.0f s", segundos);
    }

    public static String decimal(double valor, int decimales) {
        return String.format(ES, "%." + decimales + "f", valor);
    }

    /** 850 m -> "850 m"; 1245,1 m -> "1,25 km". */
    public static String distancia(double metros) {
        String texto;
        if (metros < 1000) {
            texto = String.format(ES, "%.0f m", metros);
        } else {
            texto = String.format(ES, "%.2f km", metros / 1000);
        }
        return texto;
    }

    public static String velocidad(double metrosPorSegundo) {
        return String.format(ES, "%.1f km/h", metrosPorSegundo * 3.6);
    }
}
