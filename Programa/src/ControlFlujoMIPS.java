/**
 * Nombre: ControlFlujoMIPS
 * Descripcion: Traduce etiquetas y saltos del codigo
 * intermedio a instrucciones MIPS.
 */
public class ControlFlujoMIPS {

  private final GeneradorMIPS generador;

  /**
   * Nombre: ControlFlujoMIPS
   * Descripcion: Inicializa el modulo encargado de generar
   * etiquetas, saltos condicionales e incondicionales en MIPS.
   * Entradas: Instancia del generador MIPS.
   * Salidas: Modulo de control de flujo inicializado.
   * Restricciones: El generador no debe ser nulo.
   *
   * @param generador Instancia del generador MIPS.
   */
  public ControlFlujoMIPS(GeneradorMIPS generador) {
    this.generador = generador;
  }

  /**
   * Nombre: generarEtiqueta
   * Descripcion: Traduce una etiqueta del codigo intermedio.
   * Entradas: Instruccion con formato "etiqueta:".
   * Salidas: Etiqueta en codigo MIPS.
   *
   * @param instruccion Etiqueta del codigo intermedio.
   */
  void generarEtiqueta(String instruccion) {
    generador.emitir("");

    generador.emitir(instruccion);
  }

  /**
   * Nombre: generarSalto
   * Descripcion: Traduce un salto incondicional.
   * Entradas: Instruccion con formato "goto etiqueta".
   * Salidas: Instruccion j seguida de nop.
   *
   * @param instruccion Salto del codigo intermedio.
   */
  void generarSalto(String instruccion) {
    String etiqueta = instruccion.substring(5).trim();

    generador.emitir("    j " + etiqueta);
    generador.emitir("    nop");
  }

  /**
   * Nombre: generarSaltoCondicional
   * Descripcion: Traduce un salto condicional.
   * Entradas: Instruccion con formato "if cond goto etiqueta".
   * Salidas: Instruccion bne contra $zero seguida de nop.
   * Restricciones: La condicion debe ser booleana.
   *
   * @param instruccion Salto condicional del codigo intermedio.
   */
  void generarSaltoCondicional(String instruccion) {
    String[] componentes = instruccion.split("\\s+");

    if (componentes.length != 4
        || !componentes[2].equals("goto")) {
      throw new IllegalArgumentException(
          "Salto condicional invalido: " + instruccion
      );
    }

    String registro = generador.obtenerRegistroOperando(
        componentes[1], "$t8", "$f20"
    );

    generador.emitir(
        "    bne " + registro + ", $zero, " + componentes[3]
    );

    generador.emitir("    nop");
  }
}
