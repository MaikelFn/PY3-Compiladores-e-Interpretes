/**
 * Nombre: ArreglosMIPS
 * Descripcion: Traduce los accesos a elementos de arreglos.
 */
public class ArreglosMIPS {

  private final GeneradorMIPS generador;
  private boolean requiereManejadorErrorIndice;

  public ArreglosMIPS(GeneradorMIPS generador) {
    this.generador = generador;
  }

  void reiniciar() {
    requiereManejadorErrorIndice = false;
  }

  /**
   * Nombre: obtenerNombreArreglo
   * Descripcion: Extrae el nombre de un arreglo.
   * Entradas: Acceso a un elemento del arreglo.
   * Salidas: Nombre del arreglo.
   */
  private String obtenerNombreArreglo(String acceso) {
    int posicionInicio = acceso.indexOf("[");

    return acceso.substring(0, posicionInicio).trim();
  }

  /**
   * Nombre: obtenerIndice
   * Descripcion: Extrae el indice utilizado en un arreglo.
   * Entradas: Acceso a un elemento del arreglo.
   * Salidas: Indice del arreglo.
   */
  private String obtenerIndice(String acceso) {
    int posicionInicio = acceso.indexOf("[");
    int posicionFin = acceso.indexOf("]");

    return acceso.substring(posicionInicio + 1, posicionFin).trim();
  }

  /**
   * Nombre: generarDireccionElemento
   * Descripcion: Calcula la direccion de un elemento.
   * Entradas: Acceso a un elemento del arreglo.
   * Salidas: Direccion calculada en $t9.
   * Restricciones: Cada elemento ocupa 4 bytes.
   */
  private void generarDireccionElemento(String acceso) {
    String nombre = obtenerNombreArreglo(acceso);
    String indice = obtenerIndice(acceso);
    int dimension = generador.obtenerDimensionArreglo(nombre);

    String registroIndice =
        generador.obtenerRegistroOperando(
            indice, "$t8", "$f20"
        );

    generador.emitir(
        "    bltz " + registroIndice + ", __error_indice_arreglo"
    );
    generador.emitir("    nop");
    generador.emitir("    li $t9, " + dimension);
    generador.emitir(
        "    bge " + registroIndice
        + ", $t9, __error_indice_arreglo"
    );
    generador.emitir("    nop");

    generador.emitir(
        "    sll $t9, " + registroIndice + ", 2"
    );

    generador.cargarDireccionVariable(nombre, "$t8");

    generador.emitir(
        "    addu $t9, $t8, $t9"
    );

    requiereManejadorErrorIndice = true;
  }

  void generarManejadorErrorIndice() {
    if (!requiereManejadorErrorIndice) {
      return;
    }

    generador.emitir("");
    generador.emitir("__error_indice_arreglo:");
    generador.emitir("    li $v0, 10");
    generador.emitir("    syscall");
  }

  /**
   * Nombre: generarAsignacionDesdeArreglo
   * Descripcion: Carga un elemento de un arreglo.
   * Entradas: Temporal destino y acceso al arreglo.
   * Salidas: Valor del elemento en un registro.
   */
  void generarAsignacionDesdeArreglo(
      String destino, String origen
  ) {
    String nombre = obtenerNombreArreglo(origen);
    String tipo = generador.obtenerTipoOperando(nombre);

    generarDireccionElemento(origen);

    String registro =
        generador.asignarRegistroTemporal(destino);

    if (registro == null) {
      throw new IllegalStateException(
          "No hay registros disponibles para: " + destino
      );
    }

    if ("float".equals(tipo)) {
      generador.emitir(
          "    l.s " + registro + ", 0($t9)"
      );
    } else {
      generador.emitir(
          "    lw " + registro + ", 0($t9)"
      );
    }
  }

  /**
   * Nombre: generarAsignacionElementoArreglo
   * Descripcion: Almacena un valor en un arreglo.
   * Entradas: Acceso al arreglo y operando origen.
   * Salidas: Valor almacenado en memoria.
   */
  void generarAsignacionElementoArreglo(
      String destino, String origen
  ) {
    String nombre = obtenerNombreArreglo(destino);
    String tipo = generador.obtenerTipoOperando(nombre);

    generarDireccionElemento(destino);

    String registro =
        generador.obtenerRegistroOperando(
            origen, "$t8", "$f20"
        );

    if ("float".equals(tipo)) {
      generador.emitir(
          "    s.s " + registro + ", 0($t9)"
      );
    } else {
      generador.emitir(
          "    sw " + registro + ", 0($t9)"
      );
    }
  }
}
