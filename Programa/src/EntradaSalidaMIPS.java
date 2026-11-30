/**
 * Nombre: EntradaSalidaMIPS
 * Descripcion: Traduce las instrucciones de entrada
 * y salida del codigo intermedio a syscalls de MIPS.
 */
public class EntradaSalidaMIPS {

  private final GeneradorMIPS generador;

  private static final boolean SALTO_LINEA_EN_WRITE = true;

  private int contadorWrite = 0;

  public EntradaSalidaMIPS(GeneradorMIPS generador) {
    this.generador = generador;
  }

  /**
   * Nombre: reiniciar
   * Descripcion: Reinicia el contador de etiquetas
   * utilizadas en las impresiones booleanas.
   */
  void reiniciar() {
    contadorWrite = 0;
  }

  /**
   * Nombre: generarDatos
   * Descripcion: Declara las cadenas utilizadas
   * para imprimir valores booleanos.
   * Salidas: Declaraciones en la seccion de datos.
   */
  void generarDatos() {
    generador.emitir("    __bool_true: .asciiz \"true\"");
    generador.emitir("    __bool_false: .asciiz \"false\"");
  }

  /**
   * Nombre: generarWrite
   * Descripcion: Traduce una instruccion write usando
   * los syscalls de QtSpim segun el tipo del temporal.
   * Entradas: Instruccion con formato "write temporal".
   * Salidas: Instrucciones MIPS de impresion.
   *
   * @param instruccion Instruccion write del codigo intermedio.
   */
  void generarWrite(String instruccion) {
    String operando = instruccion.substring(6).trim();

    String tipo = generador.obtenerTipoOperando(operando);

    String registro = generador.obtenerRegistroOperando(
        operando, "$t8", "$f20"
    );

    switch (tipo) {
      case "int":
        generador.emitir("    li $v0, 1");
        generador.emitir("    move $a0, " + registro);
        break;

      case "float":
        generador.emitir("    li $v0, 2");
        generador.emitir("    mov.s $f12, " + registro);
        break;

      case "string":
        generador.emitir("    li $v0, 4");
        generador.emitir("    move $a0, " + registro);
        break;

      case "char":
        generador.emitir("    li $v0, 11");
        generador.emitir("    move $a0, " + registro);
        break;

      case "bool":
        int sufijo = contadorWrite++;

        generador.emitir("    beq " + registro
            + ", $zero, __write_falso_" + sufijo);

        generador.emitir("    nop");
        generador.emitir("    la $a0, __bool_true");
        generador.emitir("    j __write_fin_" + sufijo);
        generador.emitir("    nop");

        generador.emitir("__write_falso_" + sufijo + ":");
        generador.emitir("    la $a0, __bool_false");

        generador.emitir("__write_fin_" + sufijo + ":");
        generador.emitir("    li $v0, 4");
        break;

      default:
        throw new IllegalArgumentException(
            "Tipo no soportado en write: " + tipo
        );
    }

    generador.emitir("    syscall");

    if (SALTO_LINEA_EN_WRITE) {
      generador.emitir("    li $v0, 11");
      generador.emitir("    li $a0, 10");
      generador.emitir("    syscall");
    }
  }

  /**
   * Nombre: generarRead
   * Descripcion: Traduce una instruccion read usando
   * los syscalls de QtSpim segun el tipo del temporal.
   * Entradas: Instruccion con formato "read temporal".
   * Salidas: Valor leido en el registro del temporal.
   * Restricciones: No admite lectura de string.
   *
   * @param instruccion Instruccion read del codigo intermedio.
   */
  void generarRead(String instruccion) {
    String temporal = instruccion.substring(5).trim();

    String tipo = generador.obtenerTipoOperando(temporal);

    String registro = generador.asignarRegistroTemporal(temporal);

    if (registro == null) {
      throw new IllegalStateException(
          "No hay registros disponibles para: " + temporal
      );
    }

    switch (tipo) {
      case "int":
      case "bool":
        generador.emitir("    li $v0, 5");
        generador.emitir("    syscall");
        generador.emitir("    move " + registro + ", $v0");
        break;

      case "float":
        generador.emitir("    li $v0, 6");
        generador.emitir("    syscall");
        generador.emitir("    mov.s " + registro + ", $f0");
        break;

      case "char":
        generador.emitir("    li $v0, 12");
        generador.emitir("    syscall");
        generador.emitir("    move " + registro + ", $v0");
        break;

      default:
        throw new IllegalArgumentException(
            "Tipo no soportado en read: " + tipo
        );
    }
  }
}
