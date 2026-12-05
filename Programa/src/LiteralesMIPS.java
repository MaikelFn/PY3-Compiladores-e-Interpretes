import java.util.ArrayList;
import java.util.List;

/**
 * Nombre: LiteralesMIPS
 * Descripcion: Administra los literales y las cadenas
 * utilizadas en el codigo ensamblador MIPS.
 */
public class LiteralesMIPS {

  private final GeneradorMIPS generador;

  private final List<String> cadenas = new ArrayList<>();

  /**
   * Nombre: LiteralesMIPS
   * Descripcion: Inicializa el modulo encargado de identificar,
   * cargar y registrar los literales del codigo intermedio.
   * Entradas: Instancia del generador MIPS.
   * Salidas: Modulo de literales inicializado.
   * Restricciones: El generador no debe ser nulo.
   *
   * @param generador Instancia del generador MIPS.
   */
  public LiteralesMIPS(GeneradorMIPS generador) {
    this.generador = generador;
  }

  /**
   * Nombre: reiniciar
   * Descripcion: Limpia la lista de cadenas literales
   * registradas durante la generacion del codigo MIPS.
   * Entradas: Ninguna.
   * Salidas: Lista de cadenas vacia.
   * Restricciones: Ninguna.
   */
  void reiniciar() {
    cadenas.clear();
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
    return operando.equals("true")
        || operando.equals("false")
        || operando.matches("-?[0-9]+")
        || operando.matches("-?[0-9]+\\.[0-9]+")
        || operando.matches("\"[^\"]*\"")
        || operando.matches("'[^']'");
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
    String tipo = generador.obtenerTipoOperando(literal);

    switch (tipo) {
      case "int":
        generador.emitir("    li " + registro + ", " + literal);
        break;

      case "float":
        generador.emitir("    li.s " + registro + ", " + literal);
        break;

      case "bool":
        int valor = literal.equals("true") ? 1 : 0;
        generador.emitir("    li " + registro + ", " + valor);
        break;

      case "char":
        int caracter = literal.charAt(1);
        generador.emitir("    li " + registro + ", " + caracter);
        break;

      case "string":
        String etiqueta = registrarCadena(literal);
        generador.emitir("    la " + registro + ", " + etiqueta);
        break;
    }
  }

  /**
   * Nombre: generarLiteralesCadena
   * Descripcion: Busca los literales de cadena en el codigo
   * intermedio y los declara en la seccion de datos.
   * Entradas: Lista de instrucciones del codigo intermedio.
   * Salidas: Etiquetas .asciiz agregadas a la seccion de datos.
   *
   * @param codigoIntermedio Lista de instrucciones.
   */
  void generarLiteralesCadena(List<String> codigoIntermedio) {
    boolean tieneCadenas = false;

    for (String instruccion : codigoIntermedio) {
      int posicionInicio = instruccion.indexOf("\"");
      int posicionFin = instruccion.lastIndexOf("\"");

      if (posicionInicio != -1 && posicionFin > posicionInicio) {
        tieneCadenas = true;
        break;
      }
    }

    if (!tieneCadenas) {
      return;
    }

    generador.emitirSeccion("LITERALES DE CADENA");

    for (String instruccion : codigoIntermedio) {
      int posicionInicio = instruccion.indexOf("\"");
      int posicionFin = instruccion.lastIndexOf("\"");

      if (posicionInicio != -1 && posicionFin > posicionInicio) {
        String literal = instruccion.substring(
            posicionInicio, posicionFin + 1
        );

        registrarCadena(literal);
      }
    }
  }

  /**
   * Nombre: registrarCadena
   * Descripcion: Registra una cadena literal evitando duplicados.
   * Entradas: Literal de cadena.
   * Salidas: Etiqueta asociada a la cadena.
   *
   * @param literal Cadena que se desea registrar.
   * @return Etiqueta de la cadena en MIPS.
   */
  private String registrarCadena(String literal) {
    int posicion = cadenas.indexOf(literal);

    if (posicion == -1) {
      posicion = cadenas.size();

      cadenas.add(literal);

      generador.emitir("    __cadena" + posicion
          + ": .asciiz " + literal);
    }

    return "__cadena" + posicion;
  }
}
