/**
 * Nombre: RelacionalMIPS
 * Descripcion: Traduce las operaciones relacionales
 * del codigo intermedio a instrucciones MIPS.
 */
public class RelacionalMIPS {

  private final GeneradorMIPS generador;
  private boolean utilizaComparacionFloat = false;

  /**
   * Nombre: RelacionalMIPS
   * Descripcion: Inicializa el modulo encargado de traducir
   * operaciones relacionales a instrucciones MIPS.
   * Entradas: Instancia del generador MIPS.
   * Salidas: Modulo de operaciones relacionales inicializado.
   * Restricciones: El generador no debe ser nulo.
   *
   * @param generador Instancia del generador MIPS.
   */
  public RelacionalMIPS(GeneradorMIPS generador) {
    this.generador = generador;
  }

  /**
   * Nombre: reiniciar
   * Descripcion: Restablece el indicador que determina
   * si se utilizaron comparaciones entre valores flotantes.
   * Entradas: Ninguna.
   * Salidas: Indicador de comparaciones flotantes desactivado.
   * Restricciones: Ninguna.
   */
  void reiniciar() {
    utilizaComparacionFloat = false;
  }

  /**
   * Nombre: generarSubrutinas
   * Descripcion: Genera las subrutinas auxiliares utilizadas
   * para realizar comparaciones entre valores flotantes.
   * Entradas: Ninguna.
   * Salidas: Instrucciones MIPS de las subrutinas relacionales.
   * Restricciones: Solo genera las subrutinas si se utilizaron
   * comparaciones entre valores flotantes.
   */
  void generarSubrutinas() {
    if (utilizaComparacionFloat) {
      generarSubrutinaComparacionFloat();
    }
  }

  /**
   * Nombre: generarOperacionRelacional
   * Descripcion: Genera instrucciones MIPS para
   * comparar dos operandos del mismo tipo.
   * Entradas: Temporal destino, operandos y operador.
   * Salidas: Instrucciones MIPS de comparacion.
   * Restricciones: Los operandos deben ser del mismo
   * tipo y compatibles con el operador relacional.
   */
  void generarOperacionRelacional(
      String destino,
      String operando1,
      String operador,
      String operando2
  ) {
    generador.emitirComentario(
        "Relacional: " + destino + " = "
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

    String tipo = generador.obtenerTipoOperando(operando1);

    if (tipo.equals("float")) {
      if (operador.equals(">") || operador.equals(">=")) {
        String registroAuxiliar = registro1;
        registro1 = registro2;
        registro2 = registroAuxiliar;
      }

      generarComparacionFloat(
          registroDestino, registro1, registro2, operador
      );

    } else {
      switch (operador) {
        case "==":
          generador.emitir("    xor " + registroDestino
              + ", " + registro1 + ", " + registro2);

          generador.emitir("    sltiu " + registroDestino
              + ", " + registroDestino + ", 1");
          break;

        case "!=":
          generador.emitir("    xor " + registroDestino
              + ", " + registro1 + ", " + registro2);

          generador.emitir("    sltu " + registroDestino
              + ", $zero, " + registroDestino);
          break;

        case ">":
        case "<":
        case ">=":
        case "<=":
          if (operador.equals(">") || operador.equals("<=")) {
            String registroAuxiliar = registro1;
            registro1 = registro2;
            registro2 = registroAuxiliar;
          }

          generador.emitir("    slt " + registroDestino
              + ", " + registro1 + ", " + registro2);

          if (operador.equals(">=") || operador.equals("<=")) {
            generador.emitir("    xori " + registroDestino
                + ", " + registroDestino + ", 1");
          }
          break;

        default:
          throw new IllegalArgumentException(
              "Operador relacional no reconocido: " + operador
          );
      }
    }
  }

  /**
   * Nombre: generarComparacionFloat
   * Descripcion: Genera la llamada a la subrutina
   * correspondiente para comparar flotantes.
   * Entradas: Registro destino, registros operandos
   * y operador relacional.
   * Salidas: Instrucciones MIPS para realizar la llamada.
   */
  private void generarComparacionFloat(
      String registroDestino,
      String registro1,
      String registro2,
      String operador
  ) {
    utilizaComparacionFloat = true;

    generador.emitir("    mov.s $f12, " + registro1);
    generador.emitir("    mov.s $f24, " + registro2);

    switch (operador) {
      case ">":
      case "<":
        generador.emitir("    jal __compararFloat");
        break;

      case ">=":
      case "<=":
        generador.emitir("    jal __compararFloatIgual");
        break;

      case "==":
        generador.emitir("    jal __igualdadFloat");
        break;

      case "!=":
        generador.emitir("    jal __diferenciaFloat");
        break;

      default:
        throw new IllegalArgumentException(
            "Operador relacional no reconocido: " + operador
        );
    }

    generador.emitir("    nop");

    generador.emitir("    move " + registroDestino + ", $v0");
  }

  /**
   * Nombre: generarSubrutinaComparacionFloat
   * Descripcion: Genera las subrutinas independientes
   * para realizar comparaciones entre flotantes.
   * Entradas: Registros $f12 y $f24.
   * Salidas: Resultado booleano en $v0.
   */
  private void generarSubrutinaComparacionFloat() {
    generador.emitirSeccion("SUBRUTINAS DE COMPARACION FLOAT");

    generador.emitirComentario("Comparacion menor que");
    generador.emitir("__compararFloat:");

    generador.emitir("    li $v0, 0");
    generador.emitir("    c.lt.s $f12, $f24");
    generador.emitir("    bc1f __compararFloat_fin");
    generador.emitir("    nop");
    generador.emitir("    li $v0, 1");

    generador.emitir("__compararFloat_fin:");
    generador.emitir("    jr $ra");
    generador.emitir("    nop");

    generador.emitirComentario("Comparacion menor o igual");
    generador.emitir("__compararFloatIgual:");

    generador.emitir("    li $v0, 0");
    generador.emitir("    c.le.s $f12, $f24");
    generador.emitir("    bc1f __compararFloatIgual_fin");
    generador.emitir("    nop");
    generador.emitir("    li $v0, 1");

    generador.emitir("__compararFloatIgual_fin:");
    generador.emitir("    jr $ra");
    generador.emitir("    nop");

    generador.emitirComentario("Comparacion de igualdad");
    generador.emitir("__igualdadFloat:");

    generador.emitir("    li $v0, 0");
    generador.emitir("    c.eq.s $f12, $f24");
    generador.emitir("    bc1f __igualdadFloat_fin");
    generador.emitir("    nop");
    generador.emitir("    li $v0, 1");

    generador.emitir("__igualdadFloat_fin:");
    generador.emitir("    jr $ra");
    generador.emitir("    nop");

    generador.emitirComentario("Comparacion de diferencia");
    generador.emitir("__diferenciaFloat:");

    generador.emitir("    li $v0, 0");
    generador.emitir("    c.eq.s $f12, $f24");
    generador.emitir("    bc1t __diferenciaFloat_fin");
    generador.emitir("    nop");
    generador.emitir("    li $v0, 1");

    generador.emitir("__diferenciaFloat_fin:");
    generador.emitir("    jr $ra");
    generador.emitir("    nop");
  }
}
