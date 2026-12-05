import java.util.ArrayList;
import java.util.List;

/**
 * Nombre: MemoriaMIPS
 * Descripcion: Administra las variables locales,
 * globales y los accesos a memoria en MIPS.
 */
public class MemoriaMIPS {

  private final GeneradorMIPS generador;

  private final List<String> nombresLocales = new ArrayList<>();
  private final List<String> tiposLocales = new ArrayList<>();
  private final List<Integer> desplazamientosLocales = new ArrayList<>();
  private final List<Integer> dimensionesLocales = new ArrayList<>();

  private final List<String> nombresTemporales = new ArrayList<>();
  private final List<String> tiposTemporales = new ArrayList<>();
  private final List<Integer> desplazamientosTemporales =
      new ArrayList<>();

  private final List<String> nombresGlobales = new ArrayList<>();
  private final List<String> tiposGlobales = new ArrayList<>();
  private final List<Integer> dimensionesGlobales = new ArrayList<>();

  /**
   * Nombre: MemoriaMIPS
   * Descripcion: Inicializa el modulo encargado de administrar
   * la memoria de variables, arreglos y temporales.
   * Entradas: Instancia del generador MIPS.
   * Salidas: Modulo de memoria inicializado.
   * Restricciones: El generador no debe ser nulo.
   *
   * @param generador Instancia del generador MIPS.
   */
  public MemoriaMIPS(GeneradorMIPS generador) {
    this.generador = generador;
  }

  /**
   * Nombre: reiniciar
   * Descripcion: Limpia la informacion registrada de las
   * variables locales, globales, arreglos y temporales.
   * Entradas: Ninguna.
   * Salidas: Estado del modulo de memoria reiniciado.
   * Restricciones: Ninguna.
   */
  void reiniciar() {
    nombresLocales.clear();
    tiposLocales.clear();
    desplazamientosLocales.clear();
    dimensionesLocales.clear();

    nombresTemporales.clear();
    tiposTemporales.clear();
    desplazamientosTemporales.clear();

    nombresGlobales.clear();
    tiposGlobales.clear();
    dimensionesGlobales.clear();
  }

  /**
   * Nombre: calcularEspacioPila
   * Descripcion: Registra las variables locales y calcula
   * el espacio necesario para el marco de pila.
   * Entradas: Nombre de la funcion y codigo intermedio.
   * Salidas: Cantidad de bytes necesarios.
   *
   * @param nombre Nombre de la funcion.
   * @param codigoIntermedio Lista de instrucciones.
   * @return Tamano del marco de pila.
   */
  int calcularEspacioPila(
      String nombre,
      List<String> codigoIntermedio
  ) {
    int espacio = 0;
    boolean dentroFuncion = false;
    boolean dentroOtraFuncion = false;

    nombresLocales.clear();
    tiposLocales.clear();
    desplazamientosLocales.clear();
    dimensionesLocales.clear();
    nombresTemporales.clear();
    tiposTemporales.clear();
    desplazamientosTemporales.clear();

    for (String instruccion : codigoIntermedio) {
      instruccion = instruccion.trim();

      if (instruccion.equals("func " + nombre + ":")) {
        dentroFuncion = true;
        continue;
      }

      if (!dentroFuncion) {
        if (instruccion.startsWith("func ")) {
          dentroOtraFuncion = true;
          continue;
        }

        if (instruccion.startsWith("endfunc ")) {
          dentroOtraFuncion = false;
          continue;
        }

        if (nombre.equals("principal")
            && !dentroOtraFuncion
            && instruccion.startsWith("temp_")) {

          espacio += registrarTemporalSpill(
              instruccion, espacio
          );
        }

        continue;
      }

      if (instruccion.startsWith("endfunc ")) {
        break;
      }

      if (instruccion.startsWith("data_")
          || instruccion.startsWith("param_")) {

        espacio += registrarVariableLocal(instruccion, espacio);

      } else if (instruccion.startsWith("temp_")) {
        espacio += registrarTemporalSpill(
            instruccion, espacio
        );
      }
    }

    espacio += 8;

    while (espacio % 8 != 0) {
      espacio++;
    }

    return espacio;
  }

  /**
   * Nombre: registrarTemporalSpill
   * Descripcion: Registra el nombre, tipo y desplazamiento
   * de un temporal para reservar su espacio en la pila.
   * Entradas: Declaracion del temporal y desplazamiento.
   * Salidas: Cantidad de bytes requeridos por el temporal.
   * Restricciones: La instruccion debe corresponder a una
   * declaracion de temporal del codigo intermedio.
   *
   * @param instruccion Declaracion del temporal.
   * @param desplazamiento Posicion relativa en la pila.
   * @return 4 si se registra el temporal o 0 si ya existe.
   */
  private int registrarTemporalSpill(
      String instruccion, int desplazamiento
  ) {
    String[] componentes = instruccion.split("\\s+", 2);
    String tipo = componentes[0].substring(5);
    String nombre = componentes[1];
    int posicion = nombresTemporales.indexOf(nombre);

    if (posicion != -1) {
      return 0;
    }

    nombresTemporales.add(nombre);
    tiposTemporales.add(tipo);
    desplazamientosTemporales.add(desplazamiento);

    return 4;
  }

  /**
   * Nombre: almacenarTemporal
   * Descripcion: Almacena el valor de un registro
   * en el espacio de pila de un temporal derramado.
   * Entradas: Nombre del temporal y registro origen.
   * Salidas: Instruccion de almacenamiento en MIPS.
   *
   * @param nombre Nombre del temporal.
   * @param registro Registro origen.
   */
  void almacenarTemporal(String nombre, String registro) {
    accederTemporal(nombre, registro, false);
  }

  /**
   * Nombre: cargarTemporal
   * Descripcion: Carga el valor de un temporal derramado
   * desde su espacio de pila en un registro MIPS.
   * Entradas: Nombre del temporal y registro destino.
   * Salidas: Instruccion de carga en MIPS.
   *
   * @param nombre Nombre del temporal.
   * @param registro Registro destino.
   */
  void cargarTemporal(String nombre, String registro) {
    accederTemporal(nombre, registro, true);
  }

  /**
   * Nombre: accederTemporal
   * Descripcion: Genera una instruccion de carga o
   * almacenamiento para un temporal en la pila.
   * Entradas: Nombre, registro y tipo de acceso.
   * Salidas: Instruccion de acceso a memoria.
   *
   * @param nombre Nombre del temporal.
   * @param registro Registro MIPS.
   * @param cargar true para cargar, false para almacenar.
   */
  private void accederTemporal(
      String nombre, String registro, boolean cargar
  ) {
    int posicion = nombresTemporales.indexOf(nombre);

    if (posicion == -1) {
      throw new IllegalStateException(
          "No se reservo espacio para el temporal: " + nombre
      );
    }

    String tipo = tiposTemporales.get(posicion);
    String operacion;

    if (tipo.equals("float")) {
      operacion = cargar ? "l.s" : "s.s";
    } else {
      operacion = cargar ? "lw" : "sw";
    }

    generador.emitir(
        "    " + operacion + " " + registro + ", "
        + desplazamientosTemporales.get(posicion) + "($fp)"
    );
  }

  /**
   * Nombre: registrarVariableLocal
   * Descripcion: Registra el nombre, tipo y desplazamiento
   * de una variable local.
   * Entradas: Declaracion y desplazamiento de la variable.
   * Salidas: Cantidad de bytes que ocupa la variable.
   *
   * @param instruccion Declaracion del codigo intermedio.
   * @param desplazamiento Posicion de la variable en la pila.
   * @return Espacio ocupado por la variable.
   */
  private int registrarVariableLocal(String instruccion, int desplazamiento) {
    String[] componentes = instruccion.split("\\s+", 2);

    String tipo = componentes[0].substring(
        componentes[0].indexOf("_") + 1
    );
    String nombre = componentes[1];

    int espacio = 4;
    Integer dimension = null;

    if (nombre.contains("[")) {
      dimension = obtenerDimension(nombre);
      espacio = dimension * 4;
      nombre = nombre.substring(0, nombre.indexOf("["));
    }

    nombresLocales.add(nombre);
    tiposLocales.add(tipo);
    desplazamientosLocales.add(desplazamiento);
    dimensionesLocales.add(dimension);

    return espacio;
  }

  /**
   * Nombre: esVariableLocal
   * Descripcion: Verifica si una variable pertenece
   * a la funcion actual.
   * Entradas: Nombre de la variable.
   * Salidas: Resultado de la busqueda.
   *
   * @param nombre Nombre de la variable.
   * @return true si la variable es local, false en caso contrario.
   */
  boolean esVariableLocal(String nombre) {
    return generador.obtenerFuncionActual() != null
        && nombresLocales.contains(nombre);
  }

  /**
   * Nombre: obtenerTipoLocal
   * Descripcion: Obtiene el tipo de dato de una variable local.
   * Entradas: Nombre de la variable.
   * Salidas: Tipo de dato de la variable.
   *
   * @param nombre Nombre de la variable.
   * @return Tipo de dato o null si la variable no existe.
   */
  String obtenerTipoLocal(String nombre) {
    int posicion = nombresLocales.indexOf(nombre);

    if (posicion == -1) {
      return null;
    }

    return tiposLocales.get(posicion);
  }

  /**
   * Nombre: obtenerDimensionArreglo
   * Descripcion: Obtiene la cantidad de elementos de un
   * arreglo registrado como variable local o global.
   * Entradas: Nombre del arreglo.
   * Salidas: Dimension del arreglo.
   * Restricciones: La variable debe corresponder a un
   * arreglo previamente registrado.
   *
   * @param nombre Nombre del arreglo.
   * @return Cantidad de elementos del arreglo.
   * @throws IllegalStateException Si el arreglo no existe
   * o la variable no corresponde a un arreglo.
   */
  int obtenerDimensionArreglo(String nombre) {
    if (esVariableLocal(nombre)) {
      int posicion = nombresLocales.indexOf(nombre);
      Integer dimension = dimensionesLocales.get(posicion);

      if (dimension == null) {
        throw new IllegalStateException(
            "La variable no es un arreglo: " + nombre
        );
      }

      return dimension;
    }

    int posicion = nombresGlobales.indexOf(nombre);
    if (posicion != -1) {
      Integer dimension = dimensionesGlobales.get(posicion);

      if (dimension != null) {
        return dimension;
      }
    }

    throw new IllegalStateException(
        "No se encontro el tamano del arreglo: " + nombre
    );
  }

  /**
   * Nombre: obtenerDesplazamientoLocal
   * Descripcion: Obtiene el desplazamiento de una variable
   * local dentro del marco de pila.
   * Entradas: Nombre de la variable.
   * Salidas: Desplazamiento respecto al registro $fp.
   *
   * @param nombre Nombre de la variable.
   * @return Desplazamiento o -1 si la variable no existe.
   */
  int obtenerDesplazamientoLocal(String nombre) {
    int posicion = nombresLocales.indexOf(nombre);

    if (posicion == -1) {
      return -1;
    }

    return desplazamientosLocales.get(posicion);
  }

  /**
   * Nombre: obtenerDimension
   * Descripcion: Extrae la dimension de un arreglo.
   * Entradas: Declaracion del arreglo.
   * Salidas: Cantidad de elementos del arreglo.
   *
   * @param declaracion Declaracion del arreglo.
   * @return Dimension del arreglo.
   */
  private int obtenerDimension(String declaracion) {
    int posicionInicio = declaracion.indexOf("[");
    int posicionFin = declaracion.indexOf("]");

    return Integer.parseInt(
        declaracion.substring(posicionInicio + 1, posicionFin)
    );
  }

  /**
   * Nombre: generarDeclaracionGlobal
   * Descripcion: Traduce una declaracion global del codigo
   * intermedio a su correspondiente directiva MIPS.
   * Salidas: Declaracion agregada a la seccion de datos.
   *
   * @param instruccion Declaracion del codigo intermedio.
   */
  void generarDeclaracionGlobal(String instruccion) {
    String[] componentes = instruccion.split("\\s+", 2);

    String tipo = componentes[0].substring(5);
    String nombre = componentes[1];

    boolean esArreglo = nombre.contains("[");
    Integer dimension = null;

    if (esArreglo) {
      dimension = obtenerDimension(nombre);
      generarDeclaracionArregloGlobal(tipo, nombre);
      nombre = nombre.substring(0, nombre.indexOf("["));
    }

    nombresGlobales.add(nombre);
    tiposGlobales.add(tipo);
    dimensionesGlobales.add(dimension);

    if (esArreglo) {
      return;
    }

    generador.emitirComentario("Declaracion de variable global");

    switch (tipo) {
      case "int":
      case "bool":
      case "string":
        generador.emitir("    " + nombre + ": .word 0");
        break;

      case "float":
        generador.emitir("    " + nombre + ": .float 0.0");
        break;

      case "char":
        generador.emitir("    " + nombre + ": .byte 0");
        break;
    }
  }

  /**
   * Nombre: generarDeclaracionArregloGlobal
   * Descripcion: Reserva espacio en memoria para un arreglo global.
   * Entradas: Tipo de dato y nombre del arreglo con su dimension.
   * Salidas: Declaracion agregada a la seccion de datos.
   * Restricciones: Solo admite arreglos de tipo int y float
   * con dimensiones constantes positivas.
   *
   * @param tipo Tipo de dato del arreglo.
   * @param declaracion Nombre y dimension del arreglo.
   */
  private void generarDeclaracionArregloGlobal(String tipo, String declaracion) {
    if (!tipo.equals("int") && !tipo.equals("float")) {
      return;
    }

    String nombre = declaracion.substring(
        0, declaracion.indexOf("[")
    );

    int espacio = obtenerDimension(declaracion) * 4;

    generador.emitirComentario(
        "Declaracion de arreglo global: " + declaracion
    );

    generador.emitir("    .align 2");
    generador.emitir("    " + nombre + ": .space " + espacio);
  }

  /**
   * Nombre: esVariableGlobal
   * Descripcion: Verifica si una variable es global.
   * Entradas: Nombre de la variable.
   * Salidas: Resultado de la busqueda.
   *
   * @param nombre Nombre de la variable.
   * @return true si la variable es global, false en caso contrario.
   */
  boolean esVariableGlobal(String nombre) {
    return nombresGlobales.contains(nombre);
  }

  /**
   * Nombre: obtenerTipoGlobal
   * Descripcion: Obtiene el tipo de dato de una variable global.
   * Entradas: Nombre de la variable.
   * Salidas: Tipo de dato de la variable.
   *
   * @param nombre Nombre de la variable.
   * @return Tipo de dato o null si la variable no existe.
   */
  String obtenerTipoGlobal(String nombre) {
    int posicion = nombresGlobales.indexOf(nombre);

    if (posicion == -1) {
      return null;
    }

    return tiposGlobales.get(posicion);
  }

  /**
   * Nombre: cargarDireccionVariable
   * Descripcion: Carga la direccion de una variable.
   * Entradas: Nombre de la variable y registro destino.
   * Salidas: Direccion de memoria en el registro indicado.
   */
  void cargarDireccionVariable(
      String nombre, String registro
  ) {
    if (esVariableLocal(nombre)) {
      int desplazamiento =
          obtenerDesplazamientoLocal(nombre);

      generador.emitir(
          "    addiu " + registro
          + ", $fp, " + desplazamiento
      );

    } else if (esVariableGlobal(nombre)) {
      generador.emitir(
          "    la " + registro + ", " + nombre
      );

    } else {
      throw new IllegalStateException(
          "Variable no reconocida: " + nombre
      );
    }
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
    accederVariable(nombre, registro, true);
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
    accederVariable(nombre, registro, false);
  }

  /**
   * Nombre: accederVariable
   * Descripcion: Genera una instruccion de carga o
   * almacenamiento para una variable local o global.
   * Entradas: Nombre, registro y tipo de acceso.
   * Salidas: Instruccion de acceso a memoria.
   *
   * @param nombre Nombre de la variable.
   * @param registro Registro MIPS.
   * @param cargar true para cargar, false para almacenar.
   */
  private void accederVariable(String nombre, String registro, boolean cargar) {
    String tipo;
    String direccion;
    String operacion;

    boolean local = esVariableLocal(nombre);

    if (local) {
      tipo = obtenerTipoLocal(nombre);
      direccion = obtenerDesplazamientoLocal(nombre) + "($fp)";

    } else if (esVariableGlobal(nombre)) {
      tipo = obtenerTipoGlobal(nombre);
      direccion = nombre;

    } else {
      throw new IllegalArgumentException(
          "Variable no registrada: " + nombre
      );
    }

    if (tipo.equals("float")) {
      operacion = cargar ? "l.s" : "s.s";

    } else if (tipo.equals("char") && !local) {
      operacion = cargar ? "lbu" : "sb";

    } else {
      operacion = cargar ? "lw" : "sw";
    }

    generador.emitir("    " + operacion + " "
        + registro + ", " + direccion);
  }
}
