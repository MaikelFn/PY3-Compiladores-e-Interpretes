/**
 * Nombre: ArreglosMIPS
 * Descripcion: Traduce los accesos a elementos de arreglos.
 */
public class ArreglosMIPS {

  private final GeneradorMIPS generador;
  private boolean utilizaArreglos = false;

  /**
   * Nombre: ArreglosMIPS
   * Descripcion: Inicializa el modulo encargado de generar
   * accesos, asignaciones y validaciones de indices de arreglos.
   * Entradas: Instancia del generador MIPS.
   * Salidas: Modulo de arreglos inicializado.
   * Restricciones: El generador no debe ser nulo.
   *
   * @param generador Instancia del generador MIPS.
   */
  public ArreglosMIPS(GeneradorMIPS generador) {
    this.generador = generador;
  }

  /**
   * Nombre: reiniciar
   * Descripcion: Restablece el indicador que determina
   * si se utilizaron accesos a arreglos durante la
   * generacion del codigo MIPS.
   * Entradas: Ninguna.
   * Salidas: Indicador de uso de arreglos desactivado.
   * Restricciones: Ninguna.
   */
  void reiniciar() {
    utilizaArreglos = false;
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
   * Descripcion: Genera una llamada a la subrutina
   * que valida el indice y calcula la direccion.
   * Entradas: Acceso a un elemento del arreglo.
   * Salidas: Direccion calculada en $t9.
   */
  private void generarDireccionElemento(String acceso) {
    generador.emitirComentario(
        "Calculo de direccion: " + acceso
    );

    String nombre = obtenerNombreArreglo(acceso);
    String indice = obtenerIndice(acceso);

    int dimension = generador.obtenerDimensionArreglo(nombre);

    String registroIndice =
        generador.obtenerRegistroOperando(
            indice, "$t8", "$f20"
        );

    generador.cargarDireccionVariable(nombre, "$a0");

    generador.emitir("    move $a1, " + registroIndice);
    generador.emitir("    li $a2, " + dimension);

    generador.emitir("    jal __direccionArreglo");
    generador.emitir("    nop");

    generador.emitir("    move $t9, $v0");

    utilizaArreglos = true;
  }

  /**
   * Nombre: generarSubrutinas
   * Descripcion: Genera la subrutina de acceso
   * a arreglos y el manejador de indices invalidos.
   * Entradas MIPS: Direccion base en $a0,
   * indice en $a1 y dimension en $a2.
   * Salidas: Direccion del elemento en $v0.
   */
  void generarSubrutinas() {
    if (!utilizaArreglos) {
      return;
    }

    generador.emitirSeccion(
        "SUBRUTINA: DIRECCION Y VALIDACION DE ARREGLOS"
    );
    generador.emitir("");

    generador.emitir("__direccionArreglo:");

    generador.emitir("    bltz $a1, __error_indice_arreglo");
    generador.emitir("    nop");

    generador.emitir("    bge $a1, $a2, __error_indice_arreglo");
    generador.emitir("    nop");

    generador.emitir("    sll $v0, $a1, 2");
    generador.emitir("    addu $v0, $a0, $v0");

    generador.emitir("    jr $ra");
    generador.emitir("    nop");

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

    generador.emitirComentario("Lectura de elemento de arreglo");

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

    generador.emitirComentario("Asignacion de elemento de arreglo");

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
