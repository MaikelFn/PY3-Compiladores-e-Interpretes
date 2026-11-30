import java.util.ArrayList;
import java.util.List;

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

  private final String[] registrosEnteros = {
      "$t0", "$t1", "$t2", "$t3",
      "$t4", "$t5", "$t6", "$t7"
  };

  private final String[] registrosFlotantes = {
      "$f2", "$f4", "$f6", "$f8",
      "$f10", "$f14", "$f16", "$f18"
  };

  public RegistrosMIPS(GeneradorMIPS generador) {
    this.generador = generador;
  }

  void reiniciar() {
    nombresTemporales.clear();
    tiposTemporales.clear();
    registrosTemporales.clear();
  }

  boolean esTemporal(String nombre) {
    return nombresTemporales.contains(nombre);
  }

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
  }

  /**
   * Nombre: asignarRegistroTemporal
   * Descripcion: Asigna un registro MIPS disponible
   * a un temporal del codigo intermedio.
   * Entradas: Nombre del temporal.
   * Salidas: Registro MIPS asignado.
   *
   * @param nombre Nombre del temporal.
   * @return Registro asignado o null si no hay disponibles.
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
        return candidato;
      }
    }

    return null;
  }

  /**
   * Nombre: liberarRegistroTemporal
   * Descripcion: Libera el registro MIPS asignado a un temporal.
   * Entradas: Nombre del temporal.
   * Salidas: Registro disponible para una nueva asignacion.
   *
   * @param nombre Nombre del temporal.
   */
  private void liberarRegistroTemporal(String nombre) {
    int posicion = nombresTemporales.indexOf(nombre);

    if (posicion != -1) {
      registrosTemporales.set(posicion, null);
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

      if (registro != null
          && !tieneUsoPosterior(
              nombre, posicion, codigoIntermedio
          )) {

        liberarRegistroTemporal(nombre);
      }
    }
  }
}
