/**
 * Nombre: AsignacionesMIPS
 * Descripcion: Traduce las asignaciones del codigo
 * intermedio a instrucciones MIPS.
 */
public class AsignacionesMIPS {

  private final GeneradorMIPS generador;

  /**
   * Nombre: AsignacionesMIPS
   * Descripcion: Inicializa el modulo encargado de generar
   * asignaciones de literales, variables y temporales en MIPS.
   * Entradas: Instancia del generador MIPS.
   * Salidas: Modulo de asignaciones inicializado.
   * Restricciones: El generador no debe ser nulo.
   *
   * @param generador Instancia del generador MIPS.
   */
  public AsignacionesMIPS(GeneradorMIPS generador) {
    this.generador = generador;
  }

  /**
   * Nombre: generarAsignacionLiteral
   * Descripcion: Asigna un registro a un temporal
   * y carga el valor literal correspondiente.
   * Entradas: Nombre del temporal y valor literal.
   * Salidas: Instruccion de asignacion en codigo MIPS.
   *
   * @param temporal Nombre del temporal.
   * @param literal Valor que se desea asignar.
   */
  void generarAsignacionLiteral(String temporal, String literal) {
    generador.emitirComentario(
        "Asignacion de literal: " + temporal + " = " + literal
    );

    String registro = generador.asignarRegistroTemporal(temporal);

    generador.cargarLiteral(literal, registro);
  }

  /**
   * Nombre: generarAsignacionVariable
   * Descripcion: Almacena en una variable local o global
   * el valor de un temporal, variable u otro operando.
   * Entradas: Variable destino y operando origen.
   * Salidas: Instrucciones de carga y almacenamiento MIPS.
   *
   * @param destino Nombre de la variable destino.
   * @param origen Nombre del operando origen.
   */
  void generarAsignacionVariable(String destino, String origen) {
    generador.emitirComentario(
        "Almacenamiento en variable: " + destino + " = " + origen
    );

    String registro = generador.obtenerRegistroOperando(
        origen, "$t8", "$f20"
    );

    generador.almacenarVariable(destino, registro);
  }

  /**
   * Nombre: generarAsignacionDesdeVariable
   * Descripcion: Carga el valor de una variable
   * local o global en el registro de un temporal.
   * Entradas: Temporal destino y variable origen.
   * Salidas: Instruccion de carga en MIPS.
   *
   * @param temporal Nombre del temporal destino.
   * @param origen Nombre de la variable origen.
   */
  void generarAsignacionDesdeVariable(String temporal, String origen) {
    generador.emitirComentario(
        "Carga de variable: " + temporal + " = " + origen
    );

    String registro = generador.asignarRegistroTemporal(temporal);

    generador.cargarVariable(origen, registro);
  }
}
