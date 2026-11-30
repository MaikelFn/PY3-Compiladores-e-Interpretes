import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import java_cup.runtime.Symbol;

/**
 * Nombre: Main
 * Descripcion: Punto de entrada principal del compilador. Ejecuta el analisis lexico,
 * sintactico y genera los archivos de salida con los resultados correspondientes.
 * Salidas: Genera archivos de tokens, errores y tabla de simbolos en la carpeta salida.
 */
public class Main {

    /**
     * Nombre: main
     * Descripcion: Ejecuta la compilacion completa sobre la entrada especificada y muestra
     * el resultado final del analisis junto con las rutas de los archivos generados.
     * Salidas: No hay.
     *
     * @param args Argumentos recibidos al ejecutar el programa.
     */
    public static void main(String[] args) {

        if (SelectorArchivos.usarCodigoIntermedioExterno(args)) {
            generarDesdeCodigoIntermedioExterno(args);
            return;
        }

        String rutaEntrada = SelectorArchivos.elegirFuente(args);
        String rutaCodigoMIPS = SelectorArchivos.elegirDestino(rutaEntrada, args);
        String rutaTokens = "salida/tokens.txt";
        String rutaErroresLexicos = "salida/errores_lexicos.txt";
        String rutaErroresSintacticos = "salida/errores_sintacticos.txt";
        String rutaErroresSemanticos = "salida/errores_semanticos.txt";
        String rutaTablaSimbolos = "salida/tabla_simbolos.txt";
        String rutaCodigoIntermedio = "salida/codigo_intermedio.txt";

        boolean huboErroresLexicos = analizarLexico(
            rutaEntrada,
            rutaTokens,
            rutaErroresLexicos
        );

        boolean huboErroresSintacticos = analizarSintactico(
            rutaEntrada,
            rutaErroresSintacticos,
            rutaErroresSemanticos,
            rutaTablaSimbolos,
            rutaCodigoIntermedio,
            rutaCodigoMIPS
        );

        boolean aceptado = !huboErroresLexicos && !huboErroresSintacticos;

        System.out.println();
        if (aceptado) {
            System.out.println("El programa pertenece a la gramatica.");
        } else {
            System.out.println("El programa NO pertenece a la gramatica.");
            if (huboErroresLexicos) {
                System.out.println("Ver errores lexicos en: " + rutaErroresLexicos);
            }
            if (huboErroresSintacticos) {
                System.out.println("Ver errores sintacticos en: " + rutaErroresSintacticos);
            }
        }
    }


    /* ==========================================
       MIPS DESDE CODIGO INTERMEDIO EXTERNO
       ========================================== */

    /**
     * Nombre: generarDesdeCodigoIntermedioExterno
     * Descripcion: Genera el archivo MIPS directamente desde un archivo de
     * codigo intermedio externo, sin ejecutar el analisis del fuente.
     * Valida la estructura del archivo antes de traducir.
     * Entradas: Argumentos: --ci <codigo_intermedio> [destino.asm].
     * Salidas: Archivo .asm; no modifica los archivos de la carpeta salida
     * generados por el compilador.
     *
     * @param args Argumentos recibidos al ejecutar el programa.
     */
    private static void generarDesdeCodigoIntermedioExterno(String[] args) {

        String rutaCodigoIntermedio =
            SelectorArchivos.elegirCodigoIntermedio(args);

        String[] argumentosDestino = args.length >= 3
            ? new String[] { rutaCodigoIntermedio, args[2] }
            : new String[] { rutaCodigoIntermedio };

        String rutaCodigoMIPS = SelectorArchivos.elegirDestino(
            rutaCodigoIntermedio,
            argumentosDestino
        );

        try {
            java.util.List<String> errores =
                ValidadorCodigoIntermedio.validar(rutaCodigoIntermedio);

            if (!errores.isEmpty()) {
                System.out.println(
                    "El codigo intermedio no es valido:"
                );

                for (String error : errores) {
                    System.out.println("  - " + error);
                }

                return;
            }

            GeneradorMIPS generadorMIPS = new GeneradorMIPS();

            generadorMIPS.leerCodigoIntermedio(rutaCodigoIntermedio);
            generadorMIPS.generar();
            generadorMIPS.guardar(rutaCodigoMIPS);

            System.out.println(
                "Codigo MIPS generado desde codigo intermedio externo: "
                + rutaCodigoMIPS
            );

        } catch (IOException excepcion) {

            System.out.println(
                "Error al leer o escribir archivos: "
                + excepcion.getMessage()
            );

        } catch (RuntimeException excepcion) {

            System.out.println(
                "No se pudo generar MIPS desde el codigo intermedio: "
                + excepcion.getMessage()
            );
        }
    }


    /* ==========================================
       ANALISIS LEXICO
       ========================================== */

    /**
     * Nombre: analizarLexico
     * Descripcion: Lee el archivo de entrada, tokeniza el contenido y guarda los tokens y errores
     * lexicos en los archivos indicados.
     * Salidas: Genera un archivo de tokens y un archivo de errores lexicos.
     *
     * @param rutaEntrada Ruta del archivo fuente a analizar.
     * @param rutaTokens Ruta del archivo donde se escribiran los tokens.
     * @param rutaErrores Ruta del archivo donde se escribiran los errores lexicos.
     * @return true si hubo errores lexicos; false en caso contrario.
     */
    private static boolean analizarLexico(
        String rutaEntrada,
        String rutaTokens,
        String rutaErrores
    ) {

        boolean huboErrores = false;

        try (
            FileReader archivo = new FileReader(
                rutaEntrada,
                StandardCharsets.UTF_8
            );

            FileWriter escritorTokens = new FileWriter(
                rutaTokens,
                StandardCharsets.UTF_8
            );

            FileWriter escritorErrores = new FileWriter(
                rutaErrores,
                StandardCharsets.UTF_8
            )
        ) {

            Lexer lexer = new Lexer(archivo);

            while (true) {

                Symbol token = lexer.next_token();

                while (lexer.hayErroresPendientes()) {

                    String error =
                        lexer.obtenerSiguienteError();

                    huboErrores = true;

                    escritorErrores.write(error);
                    escritorErrores.write("\n");
                }


                if (token.sym == sym.EOF) {
                    break;
                }


                String nombreToken =
                    sym.terminalNames[token.sym];

                String lexema =
                    token.value != null
                    ? token.value.toString()
                    : "";

                int linea = token.left;


                String salida =
                    "Token: " + nombreToken
                    + " | Lexema: " + lexema
                    + " | Linea: " + linea;


                escritorTokens.write(salida);
                escritorTokens.write("\n");
            }


            while (lexer.hayErroresPendientes()) {

                String error =
                    lexer.obtenerSiguienteError();

                huboErrores = true;

                escritorErrores.write(error);
                escritorErrores.write("\n");
            }


            System.out.println(
                huboErrores
                    ? "Analisis lexico finalizado con errores."
                    : "Analisis lexico finalizado con exito."
            );


        } catch (Exception excepcion) {

            System.out.println(
                "Error durante el analisis lexico: "
                + excepcion.getMessage()
            );
        }

        return huboErrores;
    }


    /* ==========================================
       ANALISIS SINTACTICO
       ========================================== */

    /**
     * Nombre: analizarSintactico
     * Descripcion: Ejecuta el analisis sintactico del archivo de entrada, recopila errores y
     * guarda la tabla de simbolos resultante en un archivo de salida.
     * Salidas: Genera un archivo de errores sintacticos, errores semanticos y un archivo de tabla de simbolos.
     *
     * @param rutaEntrada Ruta del archivo fuente a analizar.
     * @param rutaErroresSintacticos Ruta del archivo de errores sintacticos.
     * @param rutaErroresSemanticos Ruta del archivo de errores semanticos.
     * @param rutaTablaSimbolos Ruta del archivo de salida para la tabla de simbolos.
     * @param rutaCodigoIntermedio Ruta del archivo de salida para el codigo intermedio.
     * @return true si hubo errores sintacticos o si el analisis se interrumpio; false en caso contrario.
     */
    private static boolean analizarSintactico(
        String rutaEntrada,
        String rutaErroresSintacticos,
        String rutaErroresSemanticos,
        String rutaTablaSimbolos,
        String rutaCodigoIntermedio,
        String rutaCodigoMIPS
    ) {

        Parser parser = null;
        boolean analisisInterrumpido = false;

        try (
            FileReader archivo = new FileReader(
                rutaEntrada,
                StandardCharsets.UTF_8
            )
        ) {

            Lexer lexer = new Lexer(archivo);
            parser = new Parser(lexer);
            parser.parse();

        } catch (Exception excepcion) {

            analisisInterrumpido = true;

            System.out.println();
            System.out.println(
                "El analisis sintactico se interrumpio: "
                + excepcion.getMessage()
            );
        }

        boolean huboErrores =
            analisisInterrumpido
            || (parser != null && parser.huboErrorSintactico());

        System.out.println(
            huboErrores
                ? "Analisis sintactico finalizado con errores."
                : "Analisis sintactico finalizado con exito."
        );

        /* Siempre recrea el archivo para no dejar errores viejos. */
        try (
            FileWriter escritorErrores = new FileWriter(
                rutaErroresSintacticos,
                StandardCharsets.UTF_8
            )
        ) {

            if (parser != null) {
                for (String error : parser.erroresSintacticos) {
                    escritorErrores.write(error);
                    escritorErrores.write("\n");
                }
            }

        } catch (IOException excepcion) {
            System.out.println(
                "Error al escribir errores sintacticos: "
                + excepcion.getMessage()
            );
        }

        /* Siempre recrea el archivo para no dejar errores viejos. */
        try (
            FileWriter escritorErrores = new FileWriter(
                rutaErroresSemanticos,
                StandardCharsets.UTF_8
            )
        ) {

            if (parser != null) {
                for (String error : parser.erroresSemanticos) {
                    escritorErrores.write(error);
                    escritorErrores.write("\n");
                }
            }

        } catch (IOException excepcion) {
            System.out.println(
                "Error al escribir errores semanticos: "
                + excepcion.getMessage()
            );
        }

        if (parser != null) {
            System.out.println(
                parser.huboErrorSemantico()
                    ? "Analisis semantico finalizado con errores."
                    : "Analisis semantico finalizado con exito."
            );
        } else {
            System.out.println(
                "Analisis semantico no completado."
            );
        }

        if (parser != null) {
            guardarTablaSimbolos(
                parser.getTablaSimbolos(),
                rutaTablaSimbolos
            );
        }

        if (parser != null) {
            try {
                parser.getGenerador().guardar(rutaCodigoIntermedio);

                System.out.println(
                    "Codigo intermedio guardado en: "
                    + rutaCodigoIntermedio
                );

                GeneradorMIPS generadorMIPS = new GeneradorMIPS();

                generadorMIPS.leerCodigoIntermedio(rutaCodigoIntermedio);
                generadorMIPS.generar();
                generadorMIPS.guardar(rutaCodigoMIPS);

                System.out.println(
                    "Codigo MIPS guardado en: "
                    + rutaCodigoMIPS
                );

            } catch (IOException excepcion) {
                System.out.println(
                    "Error al generar archivos de salida: "
                    + excepcion.getMessage()
                );
            }
        }

        return huboErrores;
    }


    /* ==========================================
       TABLA DE SIMBOLOS
       ========================================== */

    /**
     * Nombre: guardarTablaSimbolos
     * Descripcion: Escribe en un archivo la informacion de todos los ambitos y simbolos
     * registrados en la tabla de simbolos.
     * Salidas: Genera un archivo de texto con la tabla de simbolos.
     *
     * @param tabla Tabla de simbolos a exportar.
     * @param rutaSalida Ruta del archivo donde se guardara la tabla.
     */
    private static void guardarTablaSimbolos(
        TablaSimbolos tabla,
        String rutaSalida
    ) {

        try (
            FileWriter escritor = new FileWriter(
                rutaSalida,
                StandardCharsets.UTF_8
            )
        ) {

            for (
                TablaSimbolos.Ambito ambito
                : tabla.getAmbitos()
            ) {

                escritor.write(
                    "=== TABLA DE SIMBOLOS: "
                    + ambito.getRuta()
                    + " ===\n"
                );

                escritor.write(
                    String.format(
                        "%-20s %-12s %-15s %s%n",
                        "Nombre",
                        "Tipo",
                        "Categoria",
                        "Linea"
                    )
                );

                escritor.write(
                    String.format(
                        "%-20s %-12s %-15s %s%n",
                        "------",
                        "----",
                        "---------",
                        "-----"
                    )
                );

                if (ambito.getSimbolos().isEmpty()) {
                    escritor.write("(sin simbolos)\n");
                } else {

                    for (
                        TablaSimbolos.Simbolo simbolo
                        : ambito.getSimbolos()
                    ) {

                        escritor.write(
                            String.format(
                                "%-20s %-12s %-15s %d%n",
                                simbolo.getNombre(),
                                simbolo.getTipo(),
                                simbolo.getCategoria(),
                                simbolo.getLinea()
                            )
                        );
                    }
                }

                escritor.write("\n");
            }

            System.out.println(
                "Tabla de simbolos guardada en: "
                + rutaSalida
            );

        } catch (IOException excepcion) {

            System.out.println(
                "Error al guardar la tabla de simbolos: "
                + excepcion.getMessage()
            );
        }
    }

}