/**
 * Nombre: AritmeticaMIPS
 * Descripcion: Traduce las operaciones aritmeticas
 * del codigo intermedio a instrucciones MIPS.
 */
public class AritmeticaMIPS {

  private final GeneradorMIPS generador;
  private boolean utilizaPotencia = false;

  /**
   * Nombre: AritmeticaMIPS
   * Descripcion: Inicializa el modulo encargado de traducir
   * operaciones aritmeticas a instrucciones MIPS.
   * Entradas: Instancia del generador MIPS.
   * Salidas: Modulo de aritmetica inicializado.
   * Restricciones: El generador no debe ser nulo.
   *
   * @param generador Instancia del generador MIPS.
   */
  public AritmeticaMIPS(GeneradorMIPS generador) {
    this.generador = generador;
  }

  /**
   * Nombre: reiniciar
   * Descripcion: Restablece el indicador que determina
   * si se utilizaron operaciones de potencia durante
   * la generacion del codigo MIPS.
   * Entradas: Ninguna.
   * Salidas: Indicador de uso de potencia desactivado.
   * Restricciones: Ninguna.
   */
  void reiniciar() {
    utilizaPotencia = false;
  }

  /**
   * Nombre: generarSubrutinas
   * Descripcion: Genera la subrutina auxiliar de potencia
   * cuando se requiere en el codigo MIPS.
   * Entradas: Ninguna.
   * Salidas: Instrucciones MIPS de la subrutina de potencia.
   * Restricciones: Solo genera la subrutina si se utilizo
   * una operacion de potencia.
   */
  void generarSubrutinas() {
    if (utilizaPotencia) {
      generarSubrutinaPotencia();
    }
  }

  /**
   * Nombre: convertirEnteroAFloat
   * Descripcion: Convierte un valor entero almacenado
   * en un registro a un valor de punto flotante.
   * Salidas: Instrucciones de conversion MIPS.
   *
   * @param registroEntero Registro que contiene el entero.
   * @param registroFloat Registro destino de la conversion.
   * @return Registro flotante que contiene el resultado.
   */
  private String convertirEnteroAFloat(
      String registroEntero,
      String registroFloat
  ) {
    generador.emitir("    mtc1 " + registroEntero
        + ", " + registroFloat);

    generador.emitir("    cvt.s.w " + registroFloat
        + ", " + registroFloat);

    return registroFloat;
  }

  /**
   * Nombre: generarPotencia
   * Descripcion: Genera una llamada a la subrutina
   * encargada de calcular potencias enteras.
   * Entradas: Registros del destino, base y exponente.
   * Salidas: Instrucciones MIPS para llamar a la subrutina.
   * Restricciones: El exponente debe ser mayor que cero.
   *
   * @param registroDestino Registro del resultado.
   * @param registroBase Registro de la base.
   * @param registroExponente Registro del exponente.
   */
  private void generarPotencia(
      String registroDestino,
      String registroBase,
      String registroExponente
  ) {
    utilizaPotencia = true;

    generador.emitir("    move $a0, " + registroBase);
    generador.emitir("    move $a1, " + registroExponente);

    generador.emitir("    jal __potencia");
    generador.emitir("    nop");

    generador.emitir("    move " + registroDestino + ", $v0");
  }

  /**
   * Nombre: generarSubrutinaPotencia
   * Descripcion: Genera una subrutina reutilizable para
   * calcular potencias mediante multiplicaciones sucesivas.
   * Entradas: Base en $a0 y exponente en $a1.
   * Salidas: Resultado en $v0.
   * Restricciones: El exponente debe ser mayor que cero.
   */
  private void generarSubrutinaPotencia() {
    generador.emitirSeccion("SUBRUTINA: POTENCIA ENTERA");
    generador.emitir("");

    generador.emitir("__potencia:");

    generador.emitir("    blez $a1, __potencia_error");
    generador.emitir("    nop");

    generador.emitir("    li $v0, 1");

    generador.emitir("__potencia_inicio:");

    generador.emitir("    mul $v0, $v0, $a0");
    generador.emitir("    addiu $a1, $a1, -1");

    generador.emitir("    bgtz $a1, __potencia_inicio");
    generador.emitir("    nop");

    generador.emitir("    jr $ra");
    generador.emitir("    nop");

    generador.emitir("__potencia_error:");
    generador.emitir("    li $v0, 10");
    generador.emitir("    syscall");
  }

  /**
   * Nombre: generarOperacionAritmetica
   * Descripcion: Traduce una operacion aritmetica
   * del codigo intermedio a instrucciones MIPS.
   * Entradas: Temporal destino, operandos y operador.
   * Salidas: Instrucciones aritmeticas MIPS.
   *
   * @param destino Temporal que almacena el resultado.
   * @param operando1 Primer operando.
   * @param operador Operador aritmetico.
   * @param operando2 Segundo operando.
   */
  void generarOperacionAritmetica(
      String destino,
      String operando1,
      String operador,
      String operando2
  ) {
    generador.emitirComentario(
        "Aritmetica: " + destino + " = "
        + operando1 + " " + operador + " " + operando2
    );

    String registro1 = generador.obtenerRegistroOperando(
        operando1, "$t8", "$f20"
    );

    String registro2 = generador.obtenerRegistroOperando(
        operando2, "$t9", "$f22"
    );

    String registroDestino =
        generador.asignarRegistroTemporal(destino);

    String tipo = generador.obtenerTipoOperando(destino);

    if (tipo.equals("float")) {
      if (generador.obtenerTipoOperando(operando1).equals("int")) {
        registro1 = convertirEnteroAFloat(registro1, "$f20");
      }

      if (generador.obtenerTipoOperando(operando2).equals("int")) {
        registro2 = convertirEnteroAFloat(registro2, "$f22");
      }
    }

    String operacion;

    switch (operador) {
      case "+":
        operacion = tipo.equals("float") ? "add.s" : "addu";
        break;

      case "-":
        operacion = tipo.equals("float") ? "sub.s" : "subu";
        break;

      case "*":
        operacion = tipo.equals("float") ? "mul.s" : "mul";
        break;

      case "/":
        operacion = "div.s";
        break;

      case "//":
      case "mod":
        generador.emitir("    div " + registro1
            + ", " + registro2);

        operacion = operador.equals("//") ? "mflo" : "mfhi";

        generador.emitir("    " + operacion + " " + registroDestino);

        return;

      case "pot":
        generarPotencia(
            registroDestino,
            registro1,
            registro2
        );

        return;

      default:
        throw new IllegalArgumentException(
            "Operador no implementado: " + operador
        );
    }

    generador.emitir("    " + operacion + " "
        + registroDestino + ", "
        + registro1 + ", " + registro2);
  }
}
