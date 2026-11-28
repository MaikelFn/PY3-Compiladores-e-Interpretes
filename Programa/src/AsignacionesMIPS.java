/**
 * Nombre: AsignacionesMIPS
 * Descripcion: Traduce las asignaciones del codigo
 * intermedio a instrucciones MIPS.
 */
public class AsignacionesMIPS {

  private final GeneradorMIPS generador;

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
    String registro = generador.asignarRegistroTemporal(temporal);

    if (registro == null) {
      throw new IllegalStateException(
          "No hay registros disponibles para: " + temporal
      );
    }

    generador.cargarLiteral(literal, registro);
  }

  /**
   * Nombre: generarAsignacionDesdeTemporal
   * Descripcion: Almacena el valor de un temporal
   * en una variable local o global.
   * Entradas: Variable destino y temporal origen.
   * Salidas: Instruccion de almacenamiento en MIPS.
   *
   * @param destino Nombre de la variable destino.
   * @param temporal Nombre del temporal origen.
   */
  void generarAsignacionDesdeTemporal(
      String destino,
      String temporal
  ) {
    String registro = generador.obtenerRegistroOperando(
        temporal, "$t8", "$f20"
    );

    generador.almacenarVariable(destino, registro);
  }

  /**
   * Nombre: generarAsignacionEntreVariables
   * Descripcion: Copia el valor de una variable
   * local o global hacia otra variable.
   * Entradas: Variable destino y variable origen.
   * Salidas: Instrucciones de carga y almacenamiento MIPS.
   *
   * @param destino Nombre de la variable destino.
   * @param origen Nombre de la variable origen.
   */
  void generarAsignacionEntreVariables(String destino, String origen) {
    String tipo = generador.obtenerTipoOperando(origen);

    String registro = tipo.equals("float") ? "$f20" : "$t8";

    generador.cargarVariable(origen, registro);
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
    String registro = generador.asignarRegistroTemporal(temporal);

    if (registro == null) {
      throw new IllegalStateException(
          "No hay registros disponibles para: " + temporal
      );
    }

    generador.cargarVariable(origen, registro);
  }
}
