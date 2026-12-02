# Metrorrey A*

Práctica de Inteligencia Artificial - Ingeniería Informática (UPM).

Aplicación para calcular rutas entre las estaciones de las líneas 1, 2 y 3 del metro de Monterrey mediante el algoritmo A*.

## Requisitos

- Java JDK 21 o superior.
- Maven 3.9 o superior.

No es necesario instalar JavaFX ni otras librerías manualmente, Maven se encarga de descargar las dependencias.

## Desde la terminal

Descargar el repositorio:

```bash
git clone https://github.com/Javierx9/A-Estrella-Monterrey.git
cd A-Estrella-Monterrey
```

Ejecutar las pruebas:

```bash
mvn clean test
```

Arrancar la aplicación:

```bash
mvn javafx:run
```

## Desde IntelliJ IDEA

1. Abrir IntelliJ IDEA y seleccionar File > Open.
2. Seleccionar la carpeta del proyecto que contiene el pom.xml.
3. Esperar a que Maven descargue las dependencias.
4. Ejecutar la clase `es.upm.ia.metrorrey.Launcher` o utilizar el panel Maven > Plugins > javafx > javafx:run.

Para ejecutar las pruebas: Maven > Lifecycle > test.

## Desde Eclipse

1. Seleccionar File > Import > Maven > Existing Maven Projects.
2. Seleccionar la carpeta del proyecto y pulsar Finish.
3. Comprobar que el proyecto utiliza JDK 21 o superior.
4. Pulsar con el botón derecho sobre el proyecto y seleccionar Run As > Maven build...
5. Escribir `javafx:run` en Goals y pulsar Run.

Para ejecutar las pruebas se puede repetir el proceso utilizando `clean test` en Goals.

## Datos

Los archivos CSV de estaciones, tramos, transbordos y usuarios se encuentran en `src/main/resources/datos/`.

Los archivos incidencias.csv y canjes.csv se generan durante el uso de la aplicación.

## Pruebas

La aplicación cuenta con 105 pruebas automáticas que se han ejecutado correctamente.

## Uso de IA

El uso de herramientas de inteligencia artificial durante el desarrollo se detalla en el apartado correspondiente de la memoria.
