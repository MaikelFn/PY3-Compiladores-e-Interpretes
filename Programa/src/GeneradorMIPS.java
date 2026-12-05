import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Nombre: GeneradorMIPS
 * Descripcion: Traduce el codigo intermedio a lenguaje ensamblador MIPS.
 * Salidas: Archivo de codigo ensamblador con extension .asm.
 */
public class GeneradorMIPS {

  private final List<String> codigoIntermedio = new ArrayList<>();
  private final List<String> codigoMIPS = new ArrayList<>();

  private final ControlFlujoMIPS controlFlujo =
      new ControlFlujoMIPS(this);

  private final EntradaSalidaMIPS entradaSalida =
      new EntradaSalidaMIPS(this);

  private final LogicaMIPS logica =
      new LogicaMIPS(this);

  private final AritmeticaMIPS aritmetica =
      new AritmeticaMIPS(this);

  private final RelacionalMIPS relacional =
      new RelacionalMIPS(this);

  private final AsignacionesMIPS asignaciones =
      new AsignacionesMIPS(this);

  private final ArreglosMIPS arreglos =
      new ArreglosMIPS(this);

  private final LiteralesMIPS literales =
      new LiteralesMIPS(this);

  private final RegistrosMIPS registros =
      new RegistrosMIPS(this);

  private final MemoriaMIPS memoria =
      new MemoriaMIPS(this);

  private final FuncionesMIPS funciones =
      new FuncionesMIPS(this);

  private boolean inicializandoGlobales = false;

  /**
   * Nombre: emitir
   * Descripcion: Agrega una instruccion al codigo MIPS generado.
   * Entradas: Instruccion de lenguaje ensamblador.
   * Salidas: Instruccion almacenada en la lista de codigo MIPS.
   *
   * @param instruccion Instruccion MIPS.
   */
  void emitir(String instruccion) {
    codigoMIPS.add(instruccion);
  }

  /**
   * Nombre: emitirComentario
   * Descripcion: Agrega un comentario al codigo MIPS generado.
   * Entradas: Texto del comentario.
   * Salidas: Comentario almacenado en la lista de codigo MIPS.
   *
   * @param comentario Texto del comentario.
   */
  public void emitirComentario(String comentario) {
    emitir("");
    emitir("    # " + comentario);
  }

  /**
   * Nombre: emitirSeccion
   * Descripcion: Agrega un encabezado de seccion al codigo MIPS.
   * Entradas: Nombre de la seccion.
   * Salidas: Encabezado almacenado en la lista de codigo MIPS.
   *
   * @param nombre Nombre de la seccion.
   */
  public void emitirSeccion(String nombre) {
    emitir("");
    emitir("# ========================================");
    emitir("# " + nombre);
    emitir("# ========================================");
  }

  /**
   * Nombre: leerCodigoIntermedio
   * Descripcion: Lee las instrucciones del archivo de codigo intermedio.
   * Salidas: Instrucciones almacenadas en memoria.
   *
   * @param archivo Ruta del archivo de codigo intermedio.
   * @throws IOException Si ocurre un error durante la lectura.
   */
  public void leerCodigoIntermedio(String archivo) throws IOException {
    codigoIntermedio.clear();

    codigoIntermedio.addAll(
        Files.readAllLines(
            Path.of(archivo),
            StandardCharsets.UTF_8
        )
    );

    if (!codigoIntermedio.isEmpty()) {
      codigoIntermedio.set(
          0,
          codigoIntermedio.get(0).replace("\uFEFF", "").trim()
      );
    }
  }

  /**
   * Nombre: generar
   * Descripcion: Genera las secciones del codigo ensamblador MIPS.
   * Salidas: Codigo MIPS almacenado en memoria.
   */
  public void generar() {
    codigoMIPS.clear();

    literales.reiniciar();
    memoria.reiniciar();
    registros.reiniciar();
    aritmetica.reiniciar();
    relacional.reiniciar();
    arreglos.reiniciar();
    entradaSalida.reiniciar();
    funciones.reiniciar();

    generarSeccionData();
    generarSeccionText();

    aritmetica.generarSubrutinas();
    relacional.generarSubrutinas();
    arreglos.generarSubrutinas();
    entradaSalida.generarSubrutinas();
  }

  /**
   * Nombre: generarSeccionData
   * Descripcion: Genera las declaraciones globales
   * y los literales de cadenas.
   * Salidas: Seccion de datos del codigo MIPS.
   */
  private void generarSeccionData() {
    emitirSeccion("SEGMENTO DE DATOS");

    codigoMIPS.add(".data");

    for (String instruccion : codigoIntermedio) {
      instruccion = instruccion.trim();

      if (instruccion.startsWith("func ")) {
        break;
      }

      if (instruccion.startsWith("data_")) {
        memoria.generarDeclaracionGlobal(instruccion);
      }
    }

    literales.generarLiteralesCadena(codigoIntermedio);

    entradaSalida.generarDatos();
  }

  /**
   * Nombre: generarSeccionText
   * Descripcion: Genera la seccion de instrucciones MIPS,
   * las funciones y la inicializacion global.
   * Salidas: Seccion de instrucciones del codigo MIPS.
   */
  private void generarSeccionText() {
    emitirSeccion("SEGMENTO DE INSTRUCCIONES");

    codigoMIPS.add(".text");
    codigoMIPS.add(".globl main");

    for (int indice = 0; indice < codigoIntermedio.size(); indice++) {
      String instruccion = codigoIntermedio.get(indice).trim();

      if (instruccion.startsWith("func ")) {
        registros.reiniciar();

        funciones.generarInicioFuncion(
            instruccion, codigoIntermedio
        );

        if ("principal".equals(obtenerFuncionActual())) {
          generarInicializacionGlobal();
          registros.reiniciar();
        }

      } else if (instruccion.startsWith("endfunc ")) {
        funciones.generarFinFuncion();

      } else if (obtenerFuncionActual() != null) {
        generarInstruccion(instruccion);

        if (!instruccion.startsWith("param ")
            && !instruccion.startsWith("temp_")) {

          registros.liberarTemporalesSinUso(
              indice, codigoIntermedio
          );
        }
      }
    }
  }

  /**
   * Nombre: generarInicializacionGlobal
   * Descripcion: Traduce las instrucciones de inicializacion
   * de las variables globales.
   * Entradas: Codigo intermedio almacenado.
   * Salidas: Instrucciones MIPS de inicializacion.
   * Restricciones: Solo procesa instrucciones anteriores
   * a la primera funcion.
   */
  private void generarInicializacionGlobal() {
    boolean tieneInicializacion = false;

    for (String instruccion : codigoIntermedio) {
      instruccion = instruccion.trim();

      if (instruccion.startsWith("func ")) {
        break;
      }

      if (instruccion.isEmpty()
          || instruccion.startsWith("data_")
          || instruccion.startsWith("temp_")
          || instruccion.startsWith("param_")) {
        continue;
      }

      tieneInicializacion = true;
      break;
    }

    if (!tieneInicializacion) {
      return;
    }

    inicializandoGlobales = true;

    emitirSeccion("INICIALIZACION DE VARIABLES GLOBALES");

    for (int indice = 0; indice < codigoIntermedio.size(); indice++) {
      String instruccion = codigoIntermedio.get(indice).trim();

      if (instruccion.startsWith("func ")) {
        break;
      }

      generarInstruccion(instruccion);

      if (!instruccion.startsWith("param ")
          && !instruccion.startsWith("temp_")) {

        registros.liberarTemporalesSinUso(
            indice, codigoIntermedio
        );
      }
    }

    inicializandoGlobales = false;
  }

  /**
   * Nombre: generarInstruccion
   * Descripcion: Traduce una instruccion del codigo intermedio a MIPS.
   * Entradas: Instruccion del codigo intermedio.
   * Salidas: Instrucciones MIPS correspondientes.
   *
   * @param instruccion Instruccion que se desea traducir.
   */
  private void generarInstruccion(String instruccion) {
    if (instruccion.startsWith("goto ")
        || instruccion.startsWith("if ")
        || instruccion.endsWith(":")) {

      registros.sincronizarTemporales();
    }

    registros.protegerTemporales(instruccion);

    try {
      generarInstruccionProtegida(instruccion);
    } finally {
      registros.liberarTemporalesProtegidos();
    }
  }

  /**
   * Nombre: generarInstruccionProtegida
   * Descripcion: Identifica el tipo de instruccion del codigo
   * intermedio y delega su traduccion al modulo correspondiente.
   * Entradas: Instruccion del codigo intermedio.
   * Salidas: Instrucciones MIPS generadas.
   * Restricciones: Los temporales utilizados deben estar protegidos
   * antes de procesar la instruccion.
   *
   * @param instruccion Instruccion del codigo intermedio.
   */
  private void generarInstruccionProtegida(String instruccion) {
    if (instruccion.startsWith("temp_")) {
      registros.registrarTemporal(instruccion);

    } else if (instruccion.startsWith("param_")) {
      funciones.generarParametroFormal(instruccion);

    } else if (instruccion.startsWith("param ")) {
      funciones.registrarParametroReal(instruccion);

    } else if (instruccion.endsWith(":")) {

      controlFlujo.generarEtiqueta(instruccion);

    } else if (instruccion.startsWith("goto ")) {

      controlFlujo.generarSalto(instruccion);

    } else if (instruccion.startsWith("if ")) {

      controlFlujo.generarSaltoCondicional(instruccion);

    } else if (instruccion.startsWith("write ")) {

      entradaSalida.generarWrite(instruccion);

    } else if (instruccion.startsWith("read ")) {

      entradaSalida.generarRead(instruccion);

    } else if (instruccion.startsWith("return ")) {

      funciones.generarRetorno(instruccion);

    } else if (instruccion.contains(" = ")) {

      String[] componentes = instruccion.split(" = ", 2);

      String destino = componentes[0].trim();
      String origen = componentes[1].trim();

      if (registros.esTemporal(destino)
          && origen.startsWith("call ")) {

        funciones.generarLlamadaFuncion(destino, origen);

      } else if (registros.esTemporal(destino)
          && esLiteral(origen)) {

        asignaciones.generarAsignacionLiteral(destino, origen);

      } else if (destino.contains("[")
          && destino.endsWith("]")) {

        arreglos.generarAsignacionElementoArreglo(
            destino, origen
        );

      } else if (registros.esTemporal(destino)
          && origen.contains("[")
          && origen.endsWith("]")) {

        arreglos.generarAsignacionDesdeArreglo(
            destino, origen
        );

      } else if (esVariable(destino)
          && (registros.esTemporal(origen) || esVariable(origen))) {

        asignaciones.generarAsignacionVariable(destino, origen);

      } else if (registros.esTemporal(destino)
          && esVariable(origen)) {

        asignaciones.generarAsignacionDesdeVariable(destino, origen);

      } else if (registros.esTemporal(destino)
          && (origen.contains(" + ")
              || origen.contains(" - ")
              || origen.contains(" * ")
              || origen.contains(" / ")
              || origen.contains(" // ")
              || origen.contains(" mod ")
              || origen.contains(" pot "))) {

        String[] operandos = origen.split("\\s+", 3);

        aritmetica.generarOperacionAritmetica(
            destino,
            operandos[0],
            operandos[1],
            operandos[2]
        );

      } else if (registros.esTemporal(destino)
          && (origen.contains(" > ")
              || origen.contains(" < ")
              || origen.contains(" >= ")
              || origen.contains(" <= ")
              || origen.contains(" == ")
              || origen.contains(" != "))) {

        String[] operandos = origen.split("\\s+", 3);

        relacional.generarOperacionRelacional(
            destino,
            operandos[0],
            operandos[1],
            operandos[2]
        );

      } else if (registros.esTemporal(destino)
          && (origen.contains(" λ ")
              || origen.contains(" θ "))) {

        String[] operandos = origen.split("\\s+", 3);

        logica.generarOperacionLogica(
            destino,
            operandos[0],
            operandos[1],
            operandos[2]
        );

      } else if (registros.esTemporal(destino)
          && origen.startsWith("Σ ")) {

        String operando = origen.substring(2).trim();

        logica.generarNegacionLogica(destino, operando);
      }
    }
  }

  /**
   * Nombre: esVariable
   * Descripcion: Verifica si un nombre corresponde
   * a una variable local o global.
   * Entradas: Nombre del operando.
   * Salidas: Resultado de la verificacion.
   *
   * @param nombre Nombre del operando.
   * @return true si es variable, false en caso contrario.
   */
  private boolean esVariable(String nombre) {
    return memoria.esVariableLocal(nombre)
        || memoria.esVariableGlobal(nombre);
  }

  /**
   * Nombre: esLiteral
   * Descripcion: Verifica si un operando corresponde
   * a un valor literal del codigo intermedio.
   * Entradas: Operando que se desea verificar.
   * Salidas: Resultado de la verificacion.
   *
   * @param operando Operando del codigo intermedio.
   * @return true si es literal, false en caso contrario.
   */
  boolean esLiteral(String operando) {
    return literales.esLiteral(operando);
  }

  /**
   * Nombre: obtenerTipoOperando
   * Descripcion: Identifica el tipo de dato de un temporal,
   * variable local, variable global o literal.
   * Entradas: Operando del codigo intermedio.
   * Salidas: Tipo de dato del operando.
   *
   * @param operando Operando que se desea consultar.
   * @return Tipo de dato del operando.
   */
  String obtenerTipoOperando(String operando) {
    if (registros.esTemporal(operando)) {
      return registros.obtenerTipoTemporal(operando);
    }

    if (memoria.esVariableLocal(operando)) {
      return memoria.obtenerTipoLocal(operando);
    }

    if (memoria.esVariableGlobal(operando)) {
      return memoria.obtenerTipoGlobal(operando);
    }

    if (operando.equals("true") || operando.equals("false")) {
      return "bool";
    }

    if (operando.startsWith("\"") && operando.endsWith("\"")) {
      return "string";
    }

    if (operando.startsWith("'") && operando.endsWith("'")) {
      return "char";
    }

    if (operando.matches("-?[0-9]+")) {
      return "int";
    }

    if (operando.matches("-?[0-9]+\\.[0-9]+")) {
      return "float";
    }

    throw new IllegalArgumentException(
        "Operando no reconocido: " + operando
    );
  }

  /**
   * Nombre: cargarLiteral
   * Descripcion: Genera la instruccion MIPS necesaria
   * para cargar un literal en un registro.
   * Entradas: Literal y registro destino.
   * Salidas: Instruccion de carga en codigo MIPS.
   *
   * @param literal Valor literal del codigo intermedio.
   * @param registro Registro MIPS destino.
   */
  void cargarLiteral(String literal, String registro) {
    literales.cargarLiteral(literal, registro);
  }

  /**
   * Nombre: obtenerRegistroOperando
   * Descripcion: Obtiene el registro que contiene
   * el valor de un temporal, variable o literal.
   * Entradas: Operando y registros auxiliares.
   * Salidas: Registro MIPS que contiene el operando.
   *
   * @param operando Operando del codigo intermedio.
   * @param registroEntero Registro auxiliar entero.
   * @param registroFloat Registro auxiliar flotante.
   * @return Registro que contiene el operando.
   */
  String obtenerRegistroOperando(
      String operando,
      String registroEntero,
      String registroFloat
  ) {
    return registros.obtenerRegistroOperando(
        operando,
        registroEntero,
        registroFloat
    );
  }

  /**
   * Nombre: obtenerRegistrosOcupados
   * Descripcion: Consulta los registros actualmente
   * ocupados en el administrador de registros.
   *
   * @return Lista de registros ocupados.
   */
  List<String> obtenerRegistrosOcupados() {
    return registros.obtenerRegistrosOcupados();
  }

  /**
   * Nombre: cargarDireccionVariable
   * Descripcion: Solicita la direccion de una variable
   * al modulo de memoria.
   * Entradas: Nombre de la variable y registro destino.
   * Salidas: Direccion cargada en un registro.
   */
  void cargarDireccionVariable(
      String nombre, String registro
  ) {
    memoria.cargarDireccionVariable(nombre, registro);
  }

  /**
   * Nombre: obtenerDimensionArreglo
   * Descripcion: Solicita al modulo de memoria la cantidad
   * de elementos de un arreglo local o global.
   * Entradas: Nombre del arreglo.
   * Salidas: Dimension del arreglo.
   * Restricciones: El arreglo debe estar registrado.
   *
   * @param nombre Nombre del arreglo.
   * @return Cantidad de elementos del arreglo.
   */
  int obtenerDimensionArreglo(String nombre) {
    return memoria.obtenerDimensionArreglo(nombre);
  }

  /**
   * Nombre: cargarVariable
   * Descripcion: Carga el valor de una variable local
   * o global en un registro MIPS.
   * Entradas: Nombre de la variable y registro destino.
   * Salidas: Instruccion de carga en codigo MIPS.
   *
   * @param nombre Nombre de la variable.
   * @param registro Registro destino.
   */
  void cargarVariable(String nombre, String registro) {
    memoria.cargarVariable(nombre, registro);
  }

  /**
   * Nombre: almacenarVariable
   * Descripcion: Almacena el contenido de un registro
   * MIPS en una variable local o global.
   * Entradas: Nombre de la variable y registro origen.
   * Salidas: Instruccion de almacenamiento en codigo MIPS.
   *
   * @param nombre Nombre de la variable.
   * @param registro Registro origen.
   */
  void almacenarVariable(String nombre, String registro) {
    memoria.almacenarVariable(nombre, registro);
  }

  /**
   * Nombre: almacenarTemporal
   * Descripcion: Delega al modulo de memoria el almacenamiento
   * del valor de un temporal en su espacio reservado en la pila.
   * Entradas: Nombre del temporal y registro MIPS.
   * Salidas: Instruccion de almacenamiento generada.
   * Restricciones: El temporal debe tener espacio reservado.
   *
   * @param nombre Nombre del temporal.
   * @param registro Registro que contiene el valor.
   */
  void almacenarTemporal(String nombre, String registro) {
    memoria.almacenarTemporal(nombre, registro);
  }

  /**
   * Nombre: cargarTemporal
   * Descripcion: Delega al modulo de memoria la recuperacion
   * del valor de un temporal almacenado en la pila.
   * Entradas: Nombre del temporal y registro destino.
   * Salidas: Instruccion de carga generada.
   * Restricciones: El temporal debe tener espacio reservado.
   *
   * @param nombre Nombre del temporal.
   * @param registro Registro destino.
   */
  void cargarTemporal(String nombre, String registro) {
    memoria.cargarTemporal(nombre, registro);
  }

  /**
   * Nombre: asignarRegistroTemporal
   * Descripcion: Asigna un registro MIPS disponible
   * a un temporal del codigo intermedio.
   * Entradas: Nombre del temporal.
   * Salidas: Registro MIPS asignado.
   *
   * @param nombre Nombre del temporal.
   * @return Registro MIPS asignado.
   * @throws IllegalStateException Si no se puede asignar un registro.
   */
  String asignarRegistroTemporal(String nombre) {
    return registros.asignarRegistroTemporal(nombre);
  }

  /**
   * Nombre: obtenerFuncionActual
   * Descripcion: Obtiene el nombre de la funcion
   * que se esta traduciendo.
   * Salidas: Nombre de la funcion actual.
   *
   * @return Nombre de la funcion o null si no hay funcion activa.
   */
  String obtenerFuncionActual() {
    if (inicializandoGlobales) {
      return null;
    }

    return funciones.obtenerFuncionActual();
  }

  /**
   * Nombre: calcularEspacioPila
   * Descripcion: Calcula el espacio de pila necesario
   * para una funcion del codigo intermedio.
   * Entradas: Nombre de la funcion y codigo intermedio.
   * Salidas: Tamano del marco de pila.
   *
   * @param nombre Nombre de la funcion.
   * @param codigoIntermedio Lista de instrucciones.
   * @return Tamano del marco de pila.
   */
  int calcularEspacioPila(
      String nombre,
      List<String> codigoIntermedio
  ) {
    return memoria.calcularEspacioPila(
        nombre, codigoIntermedio
    );
  }

  /**
   * Nombre: guardar
   * Descripcion: Guarda el codigo MIPS generado en un archivo.
   * Salidas: Archivo de codigo ensamblador.
   *
   * @param archivo Ruta del archivo de salida.
   * @throws IOException Si ocurre un error durante la escritura.
   */
  public void guardar(String archivo) throws IOException {
    Files.write(
        Path.of(archivo),
        codigoMIPS,
        StandardCharsets.UTF_8
    );
  }
}
