import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Nombre: ValidadorCodigoIntermedio
 * Descripcion: Verifica la estructura basica de un archivo de codigo
 * intermedio externo antes de traducirlo a MIPS: que no este vacio,
 * que cada funcion abra con "func nombre:" y cierre con
 * "endfunc nombre", y que exista exactamente una funcion principal.
 * Salidas: Lista de errores encontrados (vacia si el archivo es valido).
 */
public class ValidadorCodigoIntermedio {

  private static final String FUNCION_PRINCIPAL = "principal";

  private ValidadorCodigoIntermedio() {
  }

  /**
   * Nombre: validar
   * Descripcion: Revisa la estructura del archivo de codigo intermedio.
   * Entradas: Ruta del archivo.
   * Salidas: Errores con su numero de linea.
   *
   * @param ruta Ruta del archivo de codigo intermedio.
   * @return Lista de errores; vacia si la estructura es correcta.
   * @throws IOException Si no se puede leer el archivo.
   */
  public static List<String> validar(String ruta) throws IOException {
    List<String> errores = new ArrayList<>();
    List<String> lineas = Files.readAllLines(
        Path.of(ruta), StandardCharsets.UTF_8
    );

    boolean hayInstrucciones = false;
    String funcionAbierta = null;
    int lineaApertura = 0;
    int cantidadPrincipal = 0;

    for (int i = 0; i < lineas.size(); i++) {
      String linea = lineas.get(i).replace("\uFEFF", "").trim();
      int numero = i + 1;

      if (linea.isEmpty()) {
        continue;
      }

      hayInstrucciones = true;

      if (linea.startsWith("func ")) {
        String nombre = linea.substring(5).replace(":", "").trim();

        if (!linea.endsWith(":") || nombre.isEmpty()) {
          errores.add("Linea " + numero
              + ": se esperaba 'func nombre:'");
        } else if (funcionAbierta != null) {
          errores.add("Linea " + numero + ": la funcion '" + nombre
              + "' inicia sin cerrar '" + funcionAbierta + "'");
        } else {
          funcionAbierta = nombre;
          lineaApertura = numero;

          if (nombre.equals(FUNCION_PRINCIPAL)) {
            cantidadPrincipal++;
          }
        }

      } else if (linea.startsWith("endfunc ")) {
        String nombre = linea.substring(8).trim();

        if (funcionAbierta == null) {
          errores.add("Linea " + numero
              + ": 'endfunc' sin 'func' previo");
        } else if (!funcionAbierta.equals(nombre)) {
          errores.add("Linea " + numero + ": 'endfunc " + nombre
              + "' no corresponde a la funcion '"
              + funcionAbierta + "'");
          funcionAbierta = null;
        } else {
          funcionAbierta = null;
        }
      }
    }

    if (!hayInstrucciones) {
      errores.add("El archivo de codigo intermedio esta vacio.");
      return errores;
    }

    if (funcionAbierta != null) {
      errores.add("Linea " + lineaApertura + ": la funcion '"
          + funcionAbierta + "' no tiene 'endfunc'");
    }

    if (cantidadPrincipal == 0) {
      errores.add("No se encontro la funcion '"
          + FUNCION_PRINCIPAL + "'.");
    } else if (cantidadPrincipal > 1) {
      errores.add("Hay " + cantidadPrincipal + " funciones '"
          + FUNCION_PRINCIPAL + "'; debe existir exactamente una.");
    }

    return errores;
  }
}
