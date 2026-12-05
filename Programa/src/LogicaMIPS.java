/**
 * Nombre: LogicaMIPS
 * Descripcion: Traduce operaciones logicas booleanas
 * del codigo intermedio a instrucciones MIPS.
 */
public class LogicaMIPS {

  private final GeneradorMIPS generador;

  /**
   * Nombre: LogicaMIPS
   * Descripcion: Inicializa el modulo encargado de traducir
   * operaciones logicas a instrucciones MIPS.
   * Entradas: Instancia del generador MIPS.
   * Salidas: Modulo de operaciones logicas inicializado.
   * Restricciones: El generador no debe ser nulo.
   *
   * @param generador Instancia del generador MIPS.
   */
  public LogicaMIPS(GeneradorMIPS generador) {
    this.generador = generador;
  }

  /**
   * Nombre: generarOperacionLogica
   * Descripcion: Genera instrucciones MIPS para
   * operaciones logicas binarias.
   * Entradas: Temporal destino, operandos y operador.
   * Salidas: Instrucciones MIPS and u or.
   * Restricciones: Los operandos deben ser booleanos.
   */
  void generarOperacionLogica(
      String destino,
      String operando1,
      String operador,
      String operando2
  ) {
    generador.emitirComentario(
        "Logica: " + destino + " = "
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

    String operacion;

    switch (operador) {
      case "λ":
        operacion = "and";
        break;

      case "θ":
        operacion = "or";
        break;

      default:
        throw new IllegalArgumentException(
            "Operador logico no reconocido: " + operador
        );
    }

    generador.emitir("    " + operacion + " "
        + registroDestino + ", "
        + registro1 + ", " + registro2);
  }

  /**
   * Nombre: generarNegacionLogica
   * Descripcion: Invierte el valor de un booleano.
   * Entradas: Temporal destino y operando.
   * Salidas: Instruccion MIPS xori.
   * Restricciones: El operando debe ser booleano.
   */
  void generarNegacionLogica(
      String destino,
      String operando
  ) {
    generador.emitirComentario("Negacion logica");

    String registro = generador.obtenerRegistroOperando(
        operando, "$t8", "$f20"
    );

    String registroDestino =
        generador.asignarRegistroTemporal(destino);

    generador.emitir("    xori " + registroDestino
        + ", " + registro + ", 1");
  }
}
