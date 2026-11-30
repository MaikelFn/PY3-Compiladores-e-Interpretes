import java.util.ArrayList;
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
  private int contadorParametros = 0;

  private final List<String> parametrosReales =
      new ArrayList<>();

  public FuncionesMIPS(GeneradorMIPS generador) {
    this.generador = generador;
  }

  void reiniciar() {
    funcionActual = null;
    espacioPila = 0;
    contadorParametros = 0;
    parametrosReales.clear();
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

    contadorParametros = 0;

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
   * Nombre: generarParametroFormal
   * Descripcion: Copia un argumento recibido al espacio
   * reservado para su parametro formal.
   * Entradas: Declaracion del parametro formal.
   * Salidas: Parametro almacenado en el marco de pila.
   * Restricciones: Cada argumento ocupa 4 bytes.
   */
  void generarParametroFormal(String instruccion) {
    String[] partes = instruccion.split("\\s+");

    String tipo = partes[0].substring(6);
    String nombre = partes[1];

    int desplazamiento =
        espacioPila + contadorParametros * 4;

    if ("float".equals(tipo)) {
      generador.emitir(
          "    l.s $f20, " + desplazamiento + "($sp)"
      );

      generador.almacenarVariable(nombre, "$f20");
    } else {
      generador.emitir(
          "    lw $t8, " + desplazamiento + "($sp)"
      );

      generador.almacenarVariable(nombre, "$t8");
    }

    contadorParametros++;
  }

  /**
   * Nombre: registrarParametroReal
   * Descripcion: Registra un argumento para la
   * siguiente llamada a una funcion.
   * Entradas: Instruccion param del codigo intermedio.
   * Salidas: Argumento registrado.
   */
  void registrarParametroReal(String instruccion) {
    String operando = instruccion.substring(6).trim();

    parametrosReales.add(operando);
  }

  /**
   * Nombre: generarRetorno
   * Descripcion: Coloca el valor de retorno en el registro
   * correspondiente y salta al final de la funcion.
   * Entradas: Instruccion return del codigo intermedio.
   * Salidas: Instrucciones MIPS de retorno.
   */
  void generarRetorno(String instruccion) {
    String operando = instruccion.substring(7).trim();

    String tipo = generador.obtenerTipoOperando(operando);

    String registro = generador.obtenerRegistroOperando(
        operando, "$t8", "$f20"
    );

    if ("float".equals(tipo)) {
      generador.emitir("    mov.s $f0, " + registro);
    } else {
      generador.emitir("    move $v0, " + registro);
    }

    generador.emitir("    j __fin_func_" + funcionActual);
    generador.emitir("    nop");
  }

  /**
   * Nombre: generarEnvioParametros
   * Descripcion: Reserva espacio en la pila y almacena
   * los argumentos de una llamada.
   * Entradas: Parametros reales registrados.
   * Salidas: Cantidad de bytes reservados en la pila.
   * Restricciones: Los argumentos deben ser temporales.
   */
  private int generarEnvioParametros() {
    int espacio = parametrosReales.size() * 4;

    while (espacio % 8 != 0) {
      espacio++;
    }

    if (espacio > 0) {
      generador.emitir(
          "    addiu $sp, $sp, -" + espacio
      );
    }

    for (int i = 0; i < parametrosReales.size(); i++) {
      String operando = parametrosReales.get(i);

      String tipo = generador.obtenerTipoOperando(
          operando
      );

      String registro = generador.obtenerRegistroOperando(
          operando, "$t8", "$f20"
      );

      int desplazamiento = i * 4;

      if ("float".equals(tipo)) {
        generador.emitir(
            "    s.s " + registro + ", "
            + desplazamiento + "($sp)"
        );
      } else {
        generador.emitir(
            "    sw " + registro + ", "
            + desplazamiento + "($sp)"
        );
      }
    }

    parametrosReales.clear();

    return espacio;
  }

  /**
   * Nombre: generarLlamadaFuncion
   * Descripcion: Envia los argumentos, realiza la llamada
   * y almacena el valor retornado en un temporal.
   * Entradas: Temporal destino y expresion call.
   * Salidas: Instrucciones MIPS de llamada a funcion.
   */
  void generarLlamadaFuncion(String destino, String origen) {
    String[] partes = origen.substring(5).split(",");

    String nombre = partes[0].trim();
    int cantidad = Integer.parseInt(partes[1].trim());

    if (cantidad != parametrosReales.size()) {
      throw new IllegalStateException(
          "Cantidad incorrecta de parametros para: " + nombre
      );
    }

    int espacio = generarEnvioParametros();

    generador.emitir("    jal " + nombre);
    generador.emitir("    nop");

    if (espacio > 0) {
      generador.emitir(
          "    addiu $sp, $sp, " + espacio
      );
    }

    String tipo = generador.obtenerTipoOperando(destino);

    String registro = generador.asignarRegistroTemporal(
        destino
    );

    if (registro == null) {
      throw new IllegalStateException(
          "No hay registros disponibles para: " + destino
      );
    }

    if ("float".equals(tipo)) {
      generador.emitir("    mov.s " + registro + ", $f0");
    } else {
      generador.emitir("    move " + registro + ", $v0");
    }
  }

  /**
   * Nombre: generarFinFuncion
   * Descripcion: Genera el epilogo y la finalizacion
   * de la funcion actual.
   * Salidas: Restauracion del marco de pila y retorno.
   */
  void generarFinFuncion() {
    generador.emitir("__fin_func_" + funcionActual + ":");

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
