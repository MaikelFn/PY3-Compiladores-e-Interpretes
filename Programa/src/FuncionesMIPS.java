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

  /**
   * Nombre: FuncionesMIPS
   * Descripcion: Inicializa el modulo encargado de generar
   * funciones, llamadas, parametros y retornos en MIPS.
   * Entradas: Instancia del generador MIPS.
   * Salidas: Modulo de funciones inicializado.
   * Restricciones: El generador no debe ser nulo.
   *
   * @param generador Instancia del generador MIPS.
   */
  public FuncionesMIPS(GeneradorMIPS generador) {
    this.generador = generador;
  }

  /**
   * Nombre: reiniciar
   * Descripcion: Restablece la funcion actual, el espacio
   * de pila, el contador de parametros y la lista de
   * parametros reales.
   * Entradas: Ninguna.
   * Salidas: Estado del modulo de funciones reiniciado.
   * Restricciones: Ninguna.
   */
  void reiniciar() {
    funcionActual = null;
    espacioPila = 0;
    contadorParametros = 0;
    parametrosReales.clear();
  }

  /**
   * Nombre: obtenerFuncionActual
   * Descripcion: Obtiene el nombre de la funcion que
   * se esta traduciendo a codigo MIPS.
   * Entradas: Ninguna.
   * Salidas: Nombre de la funcion actual.
   * Restricciones: Ninguna.
   *
   * @return Nombre de la funcion actual o null si no
   * se esta procesando una funcion.
   */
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

    generador.emitirSeccion("FUNCION: " + funcionActual);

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

    generador.emitirComentario(
        "Reserva de pila: " + espacioPila + " bytes"
    );

    generador.emitir("    addiu $sp, $sp, -" + espacioPila);

    generador.emitir("    sw $ra, "
        + (espacioPila - 4) + "($sp)");

    generador.emitir("    sw $fp, "
        + (espacioPila - 8) + "($sp)");
    generador.emitir("    move $fp, $sp");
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
    String[] componentes = instruccion.split("\\s+");

    String tipo = componentes[0].substring(6);
    String nombre = componentes[1];

    int desplazamiento =
        espacioPila + contadorParametros * 4;

    generador.emitirComentario(
        "Recepcion del parametro: " + nombre
    );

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

    generador.emitirComentario(
        "Valor de retorno: " + operando
    );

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
   * Nombre: reservarEspacioPila
   * Descripcion: Reserva un bloque alineado a 8 bytes
   * en la pila para argumentos o registros guardados.
   * Entradas: Cantidad de elementos de 4 bytes.
   * Salidas: Cantidad de bytes reservados.
   *
   * @param cantidad Numero de elementos a reservar.
   * @return Espacio reservado en bytes.
   */
  private int reservarEspacioPila(int cantidad) {
    int espacio = cantidad * 4;

    while (espacio % 8 != 0) {
      espacio++;
    }

    if (espacio > 0) {
      generador.emitir(
          "    addiu $sp, $sp, -" + espacio
      );
    }

    return espacio;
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
    generador.emitirComentario("Envio de parametros reales");

    int espacio = reservarEspacioPila(parametrosReales.size());

    for (int indice = 0; indice < parametrosReales.size(); indice++) {
      String operando = parametrosReales.get(indice);

      String tipo = generador.obtenerTipoOperando(
          operando
      );

      String registro = generador.obtenerRegistroOperando(
          operando, "$t8", "$f20"
      );

      int desplazamiento = indice * 4;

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
   * Nombre: guardarRegistros
   * Descripcion: Guarda los valores de los registros
   * ocupados en la pila antes de una llamada.
   * Entradas: Lista de registros ocupados.
   * Salidas: Cantidad de bytes reservados.
   *
   * @param registros Registros que deben preservarse.
   * @return Espacio reservado en la pila.
   */
  private int guardarRegistros(List<String> registros) {
    generador.emitirComentario("Preservacion de registros");

    int espacio = reservarEspacioPila(registros.size());

    for (int indice = 0; indice < registros.size(); indice++) {
      String registro = registros.get(indice);
      int desplazamiento = indice * 4;

      if (registro.startsWith("$f")) {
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

    return espacio;
  }

  /**
   * Nombre: restaurarRegistros
   * Descripcion: Recupera los valores de los registros
   * guardados antes de una llamada.
   * Entradas: Registros guardados y espacio reservado.
   * Salidas: Registros restaurados y memoria liberada.
   *
   * @param registros Registros que deben recuperarse.
   * @param espacio Cantidad de bytes reservados.
   */
  private void restaurarRegistros(
      List<String> registros, int espacio
  ) {
    generador.emitirComentario("Restauracion de registros");

    for (int indice = 0; indice < registros.size(); indice++) {
      String registro = registros.get(indice);
      int desplazamiento = indice * 4;

      if (registro.startsWith("$f")) {
        generador.emitir(
            "    l.s " + registro + ", "
            + desplazamiento + "($sp)"
        );
      } else {
        generador.emitir(
            "    lw " + registro + ", "
            + desplazamiento + "($sp)"
        );
      }
    }

    if (espacio > 0) {
      generador.emitir(
          "    addiu $sp, $sp, " + espacio
      );
    }
  }

  /**
   * Nombre: generarLlamadaFuncion
   * Descripcion: Preserva los registros, envia los
   * argumentos, realiza la llamada y recupera el retorno.
   * Entradas: Temporal destino y expresion call.
   * Salidas: Instrucciones MIPS de llamada a funcion.
   */
  void generarLlamadaFuncion(String destino, String origen) {
    String[] componentes = origen.substring(5).split(",");

    String nombre = componentes[0].trim();
    int cantidad = Integer.parseInt(componentes[1].trim());

    if (cantidad != parametrosReales.size()) {
      throw new IllegalStateException(
          "Cantidad incorrecta de parametros para: " + nombre
      );
    }

    generador.emitirComentario("Llamada a funcion: " + nombre);

    List<String> registrosGuardados =
        generador.obtenerRegistrosOcupados();

    int espacioRegistros =
        guardarRegistros(registrosGuardados);

    int espacioParametros = generarEnvioParametros();

    generador.emitir("    jal " + nombre);
    generador.emitir("    nop");

    if (espacioParametros > 0) {
      generador.emitir(
          "    addiu $sp, $sp, " + espacioParametros
      );
    }

    restaurarRegistros(
        registrosGuardados, espacioRegistros
    );

    String tipo = generador.obtenerTipoOperando(destino);

    String registro = generador.asignarRegistroTemporal(
        destino
    );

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

    generador.emitirComentario("Liberacion del marco de pila");

    generador.emitir("    lw $ra, "
        + (espacioPila - 4) + "($sp)");

    generador.emitir("    lw $fp, "
        + (espacioPila - 8) + "($sp)");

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
