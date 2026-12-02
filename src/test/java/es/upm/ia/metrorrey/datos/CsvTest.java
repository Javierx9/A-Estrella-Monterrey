package es.upm.ia.metrorrey.datos;

import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class CsvTest {

    @Test
    void conservaEspaciosEntreComillasEnIdaYVuelta() {
        java.util.List<String> campos = java.util.Arrays.asList(" texto ", "a,b", "una \"cita\"", "", "normal");
        assertEquals(campos, Csv.separar(Csv.escribirFila(campos)));
        assertEquals(java.util.Arrays.asList("a", " b ", "c"), Csv.separar(" a , \" b \" , c "));
    }

    @Test
    void elEscritorRechazaRegistrosConSaltosDeLinea() {
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> Csv.escribirFila(java.util.Arrays.asList("a\nb")));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> Csv.escribirFila(java.util.Arrays.asList("a\rb")));
    }

    @Test
    void comillasIncorrectasDanUnErrorConLaLinea() {
        String[] filas = {"1,\"sin cierre", "1,\"texto\"basura", "1,te\"xto"};
        for (String fila : filas) {
            try {
                leer("a,b\n" + fila + "\n");
                fail("No se debe aceptar " + fila);
            } catch (IOException error) {
                assertTrue(error.getMessage().contains("Línea 2"), error.getMessage());
            }
        }
    }

    @Test
    void unaCabeceraAmbiguaNoSobrescribeColumnas() {
        String[] cabeceras = {"a,a", "a,"};
        for (String cabecera : cabeceras) {
            try {
                leer(cabecera + "\n1,2\n");
                fail("No se debe aceptar una cabecera vacía o repetida");
            } catch (IOException error) {
                assertTrue(error.getMessage().contains("cabecera"), error.getMessage());
            }
        }
    }

    private static List<String> lista(String... textos) {
        List<String> lista = new ArrayList<String>();
        for (String t : textos) {
            lista.add(t);
        }
        return lista;
    }

    private static List<Csv.Fila> leer(String fichero) throws IOException {
        return Csv.leer(new BufferedReader(new StringReader(fichero)));
    }

    @Test
    void separaRespetandoComillas() {
        assertEquals(lista("a", "b, c", "d \"e\""), Csv.separar("a,\"b, c\",\"d \"\"e\"\"\""));
        assertEquals(lista("", "x", ""), Csv.separar(",x,"));
    }

    @Test
    void escribirYLeerEsReversible() throws IOException {
        String linea = Csv.escribirFila(lista("texto, con coma", "comillas \"aquí\"", "normal"));
        List<Csv.Fila> filas = leer("col1,col2,col3\n" + linea + "\n");
        assertEquals("texto, con coma", filas.get(0).get("col1"));
        assertEquals("comillas \"aquí\"", filas.get(0).get("col2"));
    }

    @Test
    void ignoraBomComentariosYLineasVacias() throws IOException {
        List<Csv.Fila> filas = leer("﻿# comentario\nlinea,si\n\nL1,sí\n# otro\nL2,no\n");
        assertEquals(2, filas.size());
        assertEquals("L1", filas.get(0).get("linea"));
        assertTrue(filas.get(0).booleano("si"));
        assertFalse(filas.get(1).booleano("si"));
    }

    @Test
    void numeroDeCamposIncorrectoDaError() {
        try {
            leer("a,b\n1,2,3\n");
            fail("Se esperaba un error por el número de campos");
        } catch (IOException e) {
            assertTrue(e.getMessage().contains("Línea 2"), e.getMessage());
        }
    }
}
