package es.upm.ia.metrorrey.datos;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.Locale;
import java.util.Map;

/** Lector y escritor mínimo de ficheros CSV separados por comas.
 * Admite campos entre comillas dobles y conserva los espacios de esos campos.
 */
public final class Csv {

    private Csv() {
    }

    //	Cada fila permite consultar sus valores usando el nombre de la columna.
    public static class Fila {

        private final int numeroLinea;
        private final Map<String, String> valores;

        // Copiamos el mapa para que la fila conserve sus valores aunque cambie el original.
        public Fila(int numeroLinea, Map<String, String> valores) {
            this.numeroLinea = numeroLinea;
            this.valores = new HashMap<String, String>(valores);
        }

        public int getNumeroLinea() {
            return numeroLinea;
        }

        /** Comprueba que la columna solicitada esté presente.
         * @throws IllegalArgumentException si la columna no existe.
         */
		 
        // Las columnas obligatorias generan un error claro si no aparecen en la cabecera.
        public String get(String columna) {
            String valor = valores.get(columna);
            if (valor == null) {
                throw new IllegalArgumentException("Falta la columna '" + columna + "' (línea " + numeroLinea + ")");
            }
            return valor;
        }

        // Devuelve una cadena vacía cuando la columna opcional no aparece.

        public String opcional(String columna) {
            String valor = valores.get(columna);
            if (valor == null) {
                valor = "";
            }
            return valor;
        }

        // Convertimos los valores aquí para informar también de la línea y columna con error.
        public int entero(String columna) {
            int numero;
            try {
                numero = Integer.parseInt(get(columna).trim());
            } catch (NumberFormatException e) {
                throw error(columna, "un número entero");
            }
            return numero;
        }

        public double decimal(String columna) {
            double numero;
            try {
                numero = Double.parseDouble(get(columna).trim());
            } catch (NumberFormatException e) {
                throw error(columna, "un número con punto decimal");
            }
            if (!Double.isFinite(numero)) {
                throw error(columna, "un número finito con punto decimal");
            }
            return numero;
        }

        // Admitimos varias formas habituales de escribir verdadero y falso.
        public boolean booleano(String columna) {
            String texto = get(columna).trim().toLowerCase(Locale.ROOT);
            boolean valor;
            if (texto.equals("si") || texto.equals("sí") || texto.equals("true") || texto.equals("1")) {
                valor = true;
            } else if (texto.equals("no") || texto.equals("false") || texto.equals("0")) {
                valor = false;
            } else {
                throw error(columna, "'si' o 'no'");
            }
            return valor;
        }

        private IllegalArgumentException error(String columna, String esperado) {
            return new IllegalArgumentException("Línea " + numeroLinea + ", columna '" + columna
                    + "': se esperaba " + esperado + " y hay '" + valores.get(columna) + "'");
        }
    }


	/** Lee todas las filas y toma la primera línea válida como cabecera.
     * El resto de líneas se convierte en filas con acceso por nombre de columna.
     * @throws IOException si una fila no tiene el mismo número de campos que la cabecera.
     */
    public static List<Fila> leer(BufferedReader lector) throws IOException {
        if (lector == null) {
            throw new IllegalArgumentException("Falta el lector CSV");
        }
        List<Fila> filas = new ArrayList<Fila>();
        List<String> cabecera = null;
        int numeroLinea = 0;
        String linea = lector.readLine();
        while (linea != null) {
            numeroLinea++;
            if (numeroLinea == 1 && linea.startsWith("﻿")) {
                linea = linea.substring(1);
            }
            if (!linea.isBlank() && !linea.stripLeading().startsWith("#")) {
                List<String> campos = separarFila(linea, numeroLinea);
                if (cabecera == null) {
                    validarCabecera(campos, numeroLinea);
                    cabecera = campos;
                } else if (campos.size() != cabecera.size()) {
                    throw new IOException("Línea " + numeroLinea + ": se esperaban " + cabecera.size()
                            + " campos y hay " + campos.size());
                } else {
                    filas.add(crearFila(numeroLinea, cabecera, campos));
                }
            }
            linea = lector.readLine();
        }
        return filas;
    }

    private static List<String> separarFila(String linea, int numeroLinea) throws IOException {
        List<String> campos;
        try {
            campos = separar(linea);
        } catch (IllegalArgumentException e) {
            throw new IOException("Línea " + numeroLinea + ": " + e.getMessage(), e);
        }
        return campos;
    }

    private static void validarCabecera(List<String> columnas, int numeroLinea) throws IOException {
        Set<String> vistas = new HashSet<String>();
        for (String columna : columnas) {
            if (columna.isEmpty() || !vistas.add(columna)) {
                throw new IOException("Línea " + numeroLinea + ": columna vacía o repetida en la cabecera: '" + columna + "'");
            }
        }
    }

    private static Fila crearFila(int numeroLinea, List<String> cabecera, List<String> campos) {
        Map<String, String> valores = new HashMap<String, String>();
        for (int i = 0; i < cabecera.size(); i++) {
            valores.put(cabecera.get(i), campos.get(i));
        }
        return new Fila(numeroLinea, valores);
    }


	 
    // Recorremos la línea controlando si estamos dentro de comillas o fuera de ellas.
    static List<String> separar(String linea) {
        List<String> campos = new ArrayList<String>();
        StringBuilder actual = new StringBuilder();
        boolean entreComillas = false;
        boolean campoCerrado = false;
        int i = 0;
        while (i < linea.length()) {
            char c = linea.charAt(i);
            // Dentro de comillas, las comas forman parte del texto y no separan campos.
            if (entreComillas) {
                if (c != '"') {
                    actual.append(c);
                } else if (i + 1 < linea.length() && linea.charAt(i + 1) == '"') {
                    actual.append('"'); // dos comillas seguidas = una comilla dentro del texto
                    i++;
                } else {
                    entreComillas = false;
                    campoCerrado = true;
                }
            } else if (c == '"') {
                if (campoCerrado || !actual.toString().isBlank()) {
                    throw new IllegalArgumentException("Comillas en una posición no válida del CSV");
                }
                actual.setLength(0);
                entreComillas = true;
            } else if (c == ',') {
                campos.add(campoCerrado ? actual.toString() : actual.toString().trim());
                actual = new StringBuilder();
                campoCerrado = false;
            } else {
                if (campoCerrado && !Character.isWhitespace(c)) {
                    throw new IllegalArgumentException("Hay texto después de las comillas de cierre del CSV");
                }
                if (!campoCerrado) {
                    actual.append(c);
                }
            }
            i++;
        }
        if (entreComillas) {
            throw new IllegalArgumentException("Faltan comillas de cierre en el CSV; cada registro debe ocupar una línea");
        }
        campos.add(campoCerrado ? actual.toString() : actual.toString().trim());
        return campos;
    }

    /** Une los campos en una línea CSV y añade comillas cuando hacen falta.
	 */
    public static String escribirFila(List<String> campos) {
        StringBuilder fila = new StringBuilder();
        for (int i = 0; i < campos.size(); i++) {
            if (i > 0) {
                fila.append(',');
            }
            fila.append(escapar(campos.get(i)));
        }
        return fila.toString();
    }

    static String escapar(String campo) {
        String resultado;
        if (campo == null) {
            resultado = "";
        } else if (campo.contains("\n") || campo.contains("\r")) {
            throw new IllegalArgumentException("Cada registro CSV debe ocupar una línea; no se admiten saltos de línea");
        } else if (campo.contains(",") || campo.contains("\"") || !campo.equals(campo.trim())) {
            resultado = "\"" + campo.replace("\"", "\"\"") + "\"";
        } else {
            resultado = campo;
        }
        return resultado;
    }
}
