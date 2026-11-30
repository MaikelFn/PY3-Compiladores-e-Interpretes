import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.awt.GraphicsEnvironment;
import java.util.Scanner;

import javax.swing.JFileChooser;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Nombre: SelectorArchivos
 * Descripcion: Permite elegir el archivo fuente y el archivo destino (.asm)
 * del compilador. Acepta argumentos de linea de comandos, un dialogo
 * grafico o, si no hay entorno grafico, una consulta por consola.
 * Salidas: Rutas del archivo fuente y del archivo MIPS a generar.
 */
public class SelectorArchivos {

  private static final String CARPETA_FUENTES = "pruebas";
  private static final String CARPETA_SALIDA = "salida";
  private static final String EXTENSION_DESTINO = ".asm";

  private SelectorArchivos() {
  }

  /**
   * Nombre: elegirFuente
   * Descripcion: Determina el archivo fuente a compilar. Prioridad:
   * primer argumento, dialogo grafico, consulta por consola.
   * Entradas: Argumentos recibidos por main.
   * Salidas: Ruta del archivo fuente existente.
   * Restricciones: Termina el programa si se cancela la seleccion
   * o el archivo no existe.
   *
   * @param args Argumentos de la linea de comandos.
   * @return Ruta del archivo fuente.
   */
  public static String elegirFuente(String[] args) {
    String ruta;

    if (args.length >= 1 && !args[0].isBlank()) {
      ruta = args[0].trim();
    } else if (hayEntornoGrafico()) {
      ruta = dialogoFuente();
    } else {
      ruta = consultarPorConsola(
          "Archivo fuente a compilar: ", null
      );
    }

    if (ruta == null || ruta.isBlank()) {
      System.out.println("No se selecciono archivo fuente.");
      System.exit(1);
    }

    if (!Files.isRegularFile(Paths.get(ruta))) {
      System.out.println("El archivo fuente no existe: " + ruta);
      System.exit(1);
    }

    return ruta;
  }

  /**
   * Nombre: elegirDestino
   * Descripcion: Determina el archivo .asm de salida. Por defecto tiene
   * el nombre del fuente con extension .asm dentro de la carpeta salida.
   * Prioridad: segundo argumento, dialogo grafico, consulta por consola.
   * Entradas: Ruta del fuente y argumentos de main.
   * Salidas: Ruta del archivo destino con extension .asm; su carpeta
   * queda creada.
   *
   * @param rutaFuente Ruta del archivo fuente elegido.
   * @param args Argumentos de la linea de comandos.
   * @return Ruta del archivo MIPS a generar.
   */
  public static String elegirDestino(String rutaFuente, String[] args) {
    String sugerido = destinoPorDefecto(rutaFuente);
    String ruta;

    if (args.length >= 2 && !args[1].isBlank()) {
      ruta = args[1].trim();
    } else if (hayEntornoGrafico()) {
      ruta = dialogoDestino(sugerido);
    } else {
      ruta = consultarPorConsola("Archivo destino .asm", sugerido);
    }

    if (ruta == null || ruta.isBlank()) {
      ruta = sugerido;
    }

    if (!ruta.toLowerCase().endsWith(EXTENSION_DESTINO)) {
      ruta = ruta + EXTENSION_DESTINO;
    }

    crearCarpetaPadre(ruta);

    return ruta;
  }

  /**
   * Nombre: destinoPorDefecto
   * Descripcion: Construye salida/<nombre del fuente>.asm.
   *
   * @param rutaFuente Ruta del archivo fuente.
   * @return Ruta destino sugerida.
   */
  static String destinoPorDefecto(String rutaFuente) {
    String nombre = Paths.get(rutaFuente).getFileName().toString();
    int punto = nombre.lastIndexOf('.');

    if (punto > 0) {
      nombre = nombre.substring(0, punto);
    }

    return Paths.get(CARPETA_SALIDA, nombre + EXTENSION_DESTINO)
        .toString();
  }

  private static boolean hayEntornoGrafico() {
    return !GraphicsEnvironment.isHeadless();
  }

  private static String dialogoFuente() {
    JFileChooser selector = new JFileChooser(
        new File(CARPETA_FUENTES).isDirectory()
            ? new File(CARPETA_FUENTES)
            : new File(".")
    );

    selector.setDialogTitle("Seleccione el archivo fuente");
    selector.setFileFilter(
        new FileNameExtensionFilter("Archivos fuente (*.txt)", "txt")
    );

    if (selector.showOpenDialog(null) != JFileChooser.APPROVE_OPTION) {
      return null;
    }

    return selector.getSelectedFile().getPath();
  }

  private static String dialogoDestino(String sugerido) {
    File archivo = new File(sugerido);
    JFileChooser selector = new JFileChooser(
        archivo.getAbsoluteFile().getParentFile().isDirectory()
            ? archivo.getAbsoluteFile().getParentFile()
            : new File(".")
    );

    selector.setDialogTitle("Seleccione el archivo destino (.asm)");
    selector.setFileFilter(
        new FileNameExtensionFilter("Codigo MIPS (*.asm)", "asm")
    );
    selector.setSelectedFile(new File(archivo.getName()));

    if (selector.showSaveDialog(null) != JFileChooser.APPROVE_OPTION) {
      return null;
    }

    return selector.getSelectedFile().getPath();
  }

  private static String consultarPorConsola(String mensaje,
                                            String porDefecto) {
    System.out.print(
        porDefecto == null
            ? mensaje
            : mensaje + " [" + porDefecto + "]: "
    );

    Scanner scanner = new Scanner(System.in);

    if (!scanner.hasNextLine()) {
      return porDefecto;
    }

    String linea = scanner.nextLine().trim();

    return linea.isEmpty() ? porDefecto : linea;
  }

  private static void crearCarpetaPadre(String ruta) {
    Path padre = Paths.get(ruta).toAbsolutePath().getParent();

    try {
      if (padre != null) {
        Files.createDirectories(padre);
      }
    } catch (Exception excepcion) {
      System.out.println(
          "No se pudo crear la carpeta destino: " + excepcion.getMessage()
      );
    }
  }
}
