import java.util.List;

/**
 * Nombre: FuncionesMIPS
 * Descripcion: Administra la generacion de funciones,
 * sus prologos, epilogos y marcos de pila.
 */
public class FuncionesMIPS {

  private final GeneradorMIPS generador;

  private String funcionActual = null;
  private int espacioPila = 0;

  public FuncionesMIPS(GeneradorMIPS generador) {
    this.generador = generador;
  }

  void reiniciar() {
    funcionActual = null;
    espacioPila = 0;
  }

  String obtenerFuncionActual() {
    return funcionActual;
  }

  /**
   * Nombre: generarInicioFuncion
   * Descripcion: Genera la etiqueta y el prologo de una funcion.
   * Entradas: Instruccion de inicio y codigo intermedio.
   * Salidas: Etiqueta y reserva del marco de pila.
   *
   * @param instruccion Inicio de funcion del codigo intermedio.
   * @param codigoIntermedio Lista de instrucciones.
   */
  void generarInicioFuncion(
      String instruccion,
      List<String> codigoIntermedio
  ) {
    funcionActual = instruccion.substring(5)
        .replace(":", "").trim();

    espacioPila = generador.calcularEspacioPila(
        funcionActual, codigoIntermedio
    );

    generador.emitir("");

    if (funcionActual.equals("principal")) {
      generador.emitir("main:");
    } else {
      generador.emitir(funcionActual + ":");
    }

    generador.emitir("    addiu $sp, $sp, -" + espacioPila);

    generador.emitir("    sw $ra, "
        + (espacioPila - 4) + "($sp)");
  }

  /**
   * Nombre: generarFinFuncion
   * Descripcion: Genera el epilogo y la finalizacion
   * de la funcion actual.
   * Salidas: Restauracion del marco de pila y retorno.
   */
  void generarFinFuncion() {
    generador.emitir("    lw $ra, "
        + (espacioPila - 4) + "($sp)");

    generador.emitir("    addiu $sp, $sp, " + espacioPila);

    if (funcionActual.equals("principal")) {
      generador.emitir("    li $v0, 10");
      generador.emitir("    syscall");
    } else {
      generador.emitir("    jr $ra");
      generador.emitir("    nop");
    }

    funcionActual = null;
    espacioPila = 0;
  }
}
