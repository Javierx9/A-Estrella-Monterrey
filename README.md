Desde la terminal
Descargar el proyecto y entrar en su carpeta:
git clone https://github.com/Javierx9/A-Estrella-Monterrey/
cd metrorrey-astar
Ejecutar las pruebas automáticas:
mvn clean test
Arrancar la aplicación:
mvn javafx:run

Desde IntelliJ IDEA
File → Open y elegir la carpeta del proyecto. IntelliJ detecta el pom.xml y lo abre como proyecto Maven.
Para arrancar la aplicación, en el panel Maven: Plugins → javafx → javafx:run. También se puede ejecutar directamente la clase es.upm.ia.metrorrey.Launcher.
Las pruebas se lanzan desde el panel Maven con Lifecycle → test.

Los datos de la red (estaciones.csv, tramos.csv, transbordos.csv y usuarios.csv) están dentro del proyecto, en src/main/resources/datos. Al ejecutarse, la aplicación crea incidencias.csv y canjes.csv en la carpeta desde la que se lanza, si no existen.
