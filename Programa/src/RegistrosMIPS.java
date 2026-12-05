import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Nombre: RegistrosMIPS
 * Descripcion: Administra los temporales y la asignacion
 * y liberacion de registros MIPS.
 */
public class RegistrosMIPS {

  private final GeneradorMIPS generador;

  private final List<String> nombresTemporales =
      new ArrayList<>();

  private final List<String> tiposTemporales =
      new ArrayList<>();

  private final List<String> registrosTemporales =
      new ArrayList<>();

  private final List<Boolean> temporalesDerramados =
      new ArrayList<>();

  private final Set<String> temporalesProtegidos =
      new HashSet<>();

  private final String[] registrosEnteros = {
      "$t0", "$t1", "$t2", "$t3",
      "$t4", "$t5", "$t6", "$t7"
  };

  private final String[] registrosFlotantes = {
      "$f2", "$f4", "$f6", "$f8",
      "$f10", "$f14", "$f16", "$f18"
  };

  /**
   * Nombre: RegistrosMIPS
   * Descripcion: Inicializa el modulo encargado de administrar
   * la asignacion, liberacion y derramamiento de registros MIPS.
   * Entradas: Instancia del generador MIPS.
   * Salidas: Modulo de registros inicializado.
   * Restricciones: El generador no debe ser nulo.
   *
   * @param generador Instancia del generador MIPS.
   */
  public RegistrosMIPS(GeneradorMIPS generador) {
    this.generador = generador;
  }

  /**
   * Nombre: reiniciar
   * Descripcion: Limpia las listas de temporales, tipos,
   * registros asignados y temporales derramados y protegidos.
   * Entradas: Ninguna.
   * Salidas: Estado del modulo de registros reiniciado.
   * Restricciones: Ninguna.
   */
  void reiniciar() {
    nombresTemporales.clear();
    tiposTemporales.clear();
    registrosTemporales.clear();
    temporalesDerramados.clear();
    temporalesProtegidos.clear();
  }

  /**
   * Nombre: esTemporal
   * Descripcion: Verifica si un nombre corresponde a un
   * temporal registrado en el modulo.
   * Entradas: Nombre del operando.
   * Salidas: Resultado de la verificacion.
   * Restricciones: Ninguna.
   *
   * @param nombre Nombre del operando.
   * @return true si el temporal esta registrado.
   */
  boolean esTemporal(String nombre) {
    return nombresTemporales.contains(nombre);
  }

  /**
   * Nombre: obtenerTipoTemporal
   * Descripcion: Busca el tipo de dato asociado a un temporal.
   * Entradas: Nombre del temporal.
   * Salidas: Tipo de dato del temporal.
   * Restricciones: Ninguna.
   *
   * @param nombre Nombre del temporal.
   * @return Tipo del temporal o null si no esta registrado.
   */
  String obtenerTipoTemporal(String nombre) {
    int posicion = nombresTemporales.indexOf(nombre);

    if (posicion == -1) {
      return null;
    }

    return tiposTemporales.get(posicion);
  }

  /**
   * Nombre: obtenerRegistrosOcupados
   * Descripcion: Obtiene los registros que actualmente
   * contienen valores de temporales.
   * Salidas: Lista de registros ocupados.
   *
   * @return Lista de registros ocupados.
   */
  List<String> obtenerRegistrosOcupados() {
    List<String> ocupados = new ArrayList<>();

    for (String registro : registrosTemporales) {
      if (registro != null) {
        ocupados.add(registro);
      }
    }

    return ocupados;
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
  String obtenerRegistroOperando(String operando,
                                 String registroEntero,
                                 String registroFloat) {
    int posicion = nombresTemporales.indexOf(operando);

    if (posicion != -1) {
      String registro = registrosTemporales.get(posicion);

      if (registro == null) {
        if (temporalesDerramados.get(posicion)) {
          String tipo = tiposTemporales.get(posicion);
          String registroAuxiliar = tipo.equals("float")
              ? registroFloat : registroEntero;

          generador.emitirComentario(
              "Recuperacion de temporal: " + operando
          );

          generador.cargarTemporal(operando, registroAuxiliar);
          return registroAuxiliar;
        }

        throw new IllegalStateException(
            "Temporal sin registro asignado: " + operando
        );
      }

      return registro;
    }

    String tipo = generador.obtenerTipoOperando(operando);

    String registro = tipo.equals("float")
        ? registroFloat : registroEntero;

    if (generador.esLiteral(operando)) {
      generador.cargarLiteral(operando, registro);
    } else {
      generador.cargarVariable(operando, registro);
    }

    return registro;
  }

  /**
   * Nombre: registrarTemporal
   * Descripcion: Registra el nombre y tipo de un temporal
   * del codigo intermedio.
   * Entradas: Declaracion del temporal.
   * Salidas: Temporal registrado en las listas.
   *
   * @param instruccion Declaracion del temporal.
   */
  void registrarTemporal(String instruccion) {
    String[] componentes = instruccion.split("\\s+", 2);

    String tipo = componentes[0].substring(5);
    String nombre = componentes[1];

    nombresTemporales.add(nombre);
    tiposTemporales.add(tipo);
    registrosTemporales.add(null);
    temporalesDerramados.add(false);
  }

  /**
   * Nombre: asignarRegistroTemporal
   * Descripcion: Asigna un registro MIPS disponible
   * a un temporal del codigo intermedio. Si no hay registros
   * libres, guarda otro temporal en su espacio de pila.
   * Entradas: Nombre del temporal.
   * Salidas: Registro MIPS asignado.
   *
   * @param nombre Nombre del temporal.
   * @return Registro asignado.
   */
  String asignarRegistroTemporal(String nombre) {
    int posicion = nombresTemporales.indexOf(nombre);

    if (posicion == -1) {
      throw new IllegalArgumentException(
          "Temporal no registrado: " + nombre
      );
    }

    String registro = registrosTemporales.get(posicion);

    if (registro != null) {
      return registro;
    }

    String tipo = tiposTemporales.get(posicion);

    String[] disponibles = tipo.equals("float")
        ? registrosFlotantes
        : registrosEnteros;

    for (String candidato : disponibles) {
      if (!registrosTemporales.contains(candidato)) {
        registrosTemporales.set(posicion, candidato);
        temporalesDerramados.set(posicion, false);
        return candidato;
      }
    }

    for (String candidato : disponibles) {
      for (int indice = 0;
          indice < registrosTemporales.size();
          indice++) {

        if (!candidato.equals(registrosTemporales.get(indice))
            || temporalesProtegidos.contains(
                nombresTemporales.get(indice)
            )) {

          continue;
        }

        generador.emitirComentario(
            "Spilling de temporal: "
            + nombresTemporales.get(indice)
        );

        generador.almacenarTemporal(
            nombresTemporales.get(indice), candidato
        );
        registrosTemporales.set(indice, null);
        temporalesDerramados.set(indice, true);

        registrosTemporales.set(posicion, candidato);
        temporalesDerramados.set(posicion, false);
        return candidato;
      }
    }

    throw new IllegalStateException(
        "No se pudo derramar un temporal para asignar: " + nombre
    );
  }

  /**
   * Nombre: protegerTemporales
   * Descripcion: Identifica los temporales utilizados en una
   * instruccion para evitar que sus registros sean derramados
   * mientras se genera el codigo MIPS correspondiente.
   * Entradas: Instruccion del codigo intermedio.
   * Salidas: Conjunto de temporales protegidos actualizado.
   * Restricciones: Los temporales deben estar registrados.
   *
   * @param instruccion Instruccion del codigo intermedio.
   */
  void protegerTemporales(String instruccion) {
    temporalesProtegidos.clear();
    instruccion = instruccion.replaceAll(
        "\"[^\"]*\"|'[^']*'", ""
    );

    String[] componentes = instruccion.split(
        "[^\\p{L}\\p{N}_]+"
    );

    for (String componente : componentes) {
      if (nombresTemporales.contains(componente)) {
        temporalesProtegidos.add(componente);
      }
    }
  }

  /**
   * Nombre: liberarTemporalesProtegidos
   * Descripcion: Elimina la proteccion de los temporales
   * utilizados durante la generacion de una instruccion.
   * Entradas: Ninguna.
   * Salidas: Conjunto de temporales protegidos vacio.
   * Restricciones: Debe ejecutarse despues de procesar
   * la instruccion correspondiente.
   */
  void liberarTemporalesProtegidos() {
    temporalesProtegidos.clear();
  }

  /**
   * Nombre: sincronizarTemporales
   * Descripcion: Almacena en la pila los temporales que
   * poseen registros asignados y libera dichos registros.
   * Entradas: Ninguna.
   * Salidas: Instrucciones de almacenamiento generadas
   * y estado de los temporales actualizado.
   * Restricciones: Los temporales deben tener espacio
   * reservado en la pila.
   */
  void sincronizarTemporales() {
    for (int indice = 0;
        indice < registrosTemporales.size();
        indice++) {

      String registro = registrosTemporales.get(indice);

      if (registro != null) {
        generador.emitirComentario(
            "Spilling de temporal: "
            + nombresTemporales.get(indice)
        );

        generador.almacenarTemporal(
            nombresTemporales.get(indice), registro
        );
        registrosTemporales.set(indice, null);
        temporalesDerramados.set(indice, true);
      }
    }
  }

  /**
   * Nombre: tieneUsoPosterior
   * Descripcion: Busca referencias posteriores a un temporal
   * dentro de la misma funcion o seccion global.
   * Entradas: Nombre del temporal y posicion actual.
   * Salidas: Resultado de la busqueda.
   *
   * @param nombre Nombre del temporal.
   * @param posicion Posicion actual en el codigo intermedio.
   * @param codigoIntermedio Lista de instrucciones.
   * @return true si existe una referencia posterior.
   */
  private boolean tieneUsoPosterior(
      String nombre,
      int posicion,
      List<String> codigoIntermedio
  ) {
    for (int indice = posicion + 1;
        indice < codigoIntermedio.size();
        indice++) {

      String instruccion = codigoIntermedio.get(indice).trim();

      if (instruccion.startsWith("endfunc ")
          || instruccion.startsWith("func ")) {
        break;
      }

      if (instruccion.startsWith("temp_")
          || instruccion.startsWith("data_")
          || instruccion.startsWith("param_")) {
        continue;
      }

      instruccion = instruccion.replaceAll("\"[^\"]*\"|'[^']*'", "");

      String[] componentes = instruccion.split(
          "[^\\p{L}\\p{N}_]+"
      );

      for (String componente : componentes) {
        if (componente.equals(nombre)) {
          return true;
        }
      }
    }

    return false;
  }

  /**
   * Nombre: liberarTemporalesSinUso
   * Descripcion: Libera los registros de temporales que
   * no presentan referencias posteriores.
   * Entradas: Posicion actual y codigo intermedio.
   * Salidas: Registros disponibles para nuevas asignaciones.
   * Restricciones: Aplicable a secuencias de ejecucion lineal.
   *
   * @param posicion Posicion actual de la instruccion.
   * @param codigoIntermedio Lista de instrucciones.
   */
  void liberarTemporalesSinUso(
      int posicion,
      List<String> codigoIntermedio
  ) {
    for (int indice = 0; indice < nombresTemporales.size(); indice++) {
      String nombre = nombresTemporales.get(indice);
      String registro = registrosTemporales.get(indice);

      if ((registro != null || temporalesDerramados.get(indice))
          && !tieneUsoPosterior(
              nombre, posicion, codigoIntermedio
          )) {

        registrosTemporales.set(indice, null);
        temporalesDerramados.set(indice, false);
      }
    }
  }
}
