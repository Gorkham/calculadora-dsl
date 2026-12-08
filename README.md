# Calculadora con Parser Combinators en Scala 3

Taller pequeño de Lenguajes de Programación (ejemplo 5). Toda la implementación está en `Calculadora.scala`, las pruebas en `Calculadora.test.scala` y las evidencias en este documento. No requiere SBT.

## Ejecución

Instalar [Scala CLI](https://scala-cli.virtuslab.org/install/) y disponer de Java. Desde esta carpeta:

```powershell
scala-cli compile Calculadora.scala --server=false --jvm system
scala-cli run Calculadora.scala --server=false --jvm system
scala-cli test Calculadora.scala Calculadora.test.scala --server=false --jvm system
```

Las directivas `//> using` fijan Scala y las dependencias; la primera ejecución necesita internet. `--server=false` evita iniciar el servidor de compilación Bloop. El programa imprime ejemplos y termina, sin menú ni entrada interactiva.

En la máquina de la validación no había Scala CLI instalado: se descargó su JAR oficial de Maven Central a `$env:TEMP\calculadora-scala-cli.jar`. Se usó `java -jar "$env:TEMP\calculadora-scala-cli.jar"` en lugar de `scala-cli` en los comandos anteriores.

## Gramática y funcionamiento

```text
expresión ::= término { ("+" | "-") término }
término   ::= factor { ("*" | "/") factor }
factor    ::= "-" factor | "(" expresión ")" | número
número    ::= [0-9]+ ("." [0-9]+)?
```

`RegexParsers` ignora espacios, tabulaciones y saltos de línea entre elementos. La gramática no tiene recursividad por la izquierda: primero consume un término/factor y después una repetición. El signo negativo pertenece al factor, no al número.

- `~` encadena parsers y conserva ambos resultados; `|` ofrece alternativas.
- `rep` recoge cero o más operaciones; `^^` transforma los resultados en nodos del AST.
- `~>` y `<~` descartan signos o delimitadores que no se necesitan en el AST.
- `foldLeft` construye el árbol desde la izquierda: `10 - 3 - 2` representa `(10 - 3) - 2`.
- El término agrupa multiplicaciones/divisiones antes de sumas/restas; los paréntesis permiten volver a analizar una expresión completa.

`Expr` es un `enum` con números, negaciones y las cuatro operaciones. `analizar` usa `parseAll`, por lo que rechaza texto sobrante. `evaluarAst` recorre el árbol recursivamente con Pattern Matching; el `for` sobre `Either` propaga el primer error. Antes de dividir comprueba `b == 0.0`, incluido `-0.0` y resultados intermedios cero.

`Calculadora.calcular` conecta análisis y evaluación con `flatMap`. La extensión delega en ese mismo método:

```scala
Calculadora.calcular("5 + 3 * 2") // estilo tradicional: Right(11.0)
"5 + 3 * 2".evaluar              // método de extensión: Right(11.0)
```

Ambas formas tienen el tipo `Either[String, Double]` y ejecutan el mismo algoritmo. La extensión permite expresar una pequeña sintaxis de dominio sobre `String`; no modifica esa clase ni agrega operadores al lenguaje Scala. Los operadores de la expresión aritmética los interpreta nuestro parser en ejecución. Las pruebas comparan ambas formas en los 19 ejemplos numéricos.

## Complemento: Type Classes e inline

`EjemplosAvanzados`, dentro del mismo archivo, es independiente del parser. `Suma[A]` define una capacidad y el objeto compañero contiene únicamente un `given Suma[Int]`. El operador de extensión `|+|` exige esa evidencia mediante `using`:

```scala
import EjemplosAvanzados.*
2 |+| 3       // compila y produce 5
// "a" |+| "b" // no compila: falta Suma[String]
```

El compilador encuentra el `given` en el compañero de `Suma`; no hace falta importarlo manualmente. La restricción depende de las instancias disponibles: si se añadiera un `given Suma[String]`, ese caso pasaría a aceptarse. No hay comprobación de tipos en ejecución.

Las pruebas usan `scala.compiletime.testing.typeChecks` y `typeCheckErrors`: verifican que el caso `Int` compila y que el caso `String` produce un diagnóstico que contiene `Suma[String]`. De este modo se ejecuta el comprobador del compilador sin dejar archivos incorrectos en el proyecto.

Como ejemplo ligero de metaprogramación, `divisorConstante` usa `inline if` y `scala.compiletime.error`:

```scala
EjemplosAvanzados.divisorConstante(4.0) // compila: 4.0
// EjemplosAvanzados.divisorConstante(0.0)
// error de compilación: El divisor constante no puede ser cero
```

Las pruebas verifican ambos casos, incluido el texto del error de compilación. La condición debe poder resolverse estáticamente; este ejemplo es para constantes, no para valores arbitrarios recibidos en ejecución. No reemplaza la detección de división por cero del AST.

Se incorporó expansión `inline` con operaciones de `scala.compiletime`, suficiente para este ejemplo pequeño. No se implementó una macro basada en Quotes. `inline` expande el cuerpo en el lugar de llamada y puede seleccionar una rama estáticamente; una macro con `scala.quoted`, `Quotes`, comillas y empalmes permite inspeccionar o construir expresiones tipadas durante la compilación. Agregar ese mecanismo no aporta nada necesario al parser de este taller. La calculadora analiza cadenas en ejecución, no en compilación.

## Evidencias reales

Validación realizada el **8 de diciembre de 2026**, en Windows. Las versiones utilizadas fueron:

| Tecnología | Versión |
| --- | --- |
| Scala CLI | 1.19.0 |
| Scala del proyecto | 3.3.7 |
| scala-parser-combinators | 2.4.0 |
| MUnit | 1.2.1 |
| Java | Oracle JDK 20.0.2, build 20.0.2+9-78, HotSpot 64-Bit |
| Biblioteca base transitiva scala-library | 2.13.16 |
| Sistema operativo | Windows 11 Home Single Language, 10.0.26300, 64 bits |

El comando `version` de Scala CLI mostró Scala 3.10.1 como predeterminado, pero **el proyecto compiló con 3.3.7**, fijado en el archivo. Scala CLI avisó que existen versiones más recientes de MUnit (1.3.6) y parser-combinators (2.5.0); se mantuvieron las versiones fijadas y comprobadas, para reproducir esta entrega.

Resultados:

- Compilación independiente de `Calculadora.scala`: código de salida **0**.
- Pruebas MUnit: código de salida **0**, **38 aprobadas, 0 fallidas**.
- Demostración: código de salida **0**.
- Los 38 casos cubren 19 evaluaciones numéricas, 3 AST, 4 divisiones por cero, 10 entradas incorrectas (incluidas vacías), 1 prueba de Type Classes y 1 prueba de `inline`.

Salida de la demostración (acentos normalizados para lectura; algunos se visualizaron incorrectamente en la captura de consola de Windows):

```text
5 + 3 * 2 => Right(11.0)
(5 + 3) * 2 => Right(16.0)
10 / 4 => Right(2.5)
-(5 + 3) => Right(-8.0)
10 / 0 => Left(División por cero)
5 + => Left(Error sintáctico en 1:4: string matching regex '[0-9]+(\.[0-9]+)?' expected but end of source found)
AST: Right(Suma(Numero(5.0),Multiplicacion(Numero(3.0),Numero(2.0))))
Tradicional: Right(11.0)
Extensión: Right(11.0)
Type Class: 5
Inline: 2.5
```

El AST evidencia que la multiplicación es hija de la suma. Las pruebas adicionales verifican también el árbol de la resta asociada a la izquierda y el de una negación con paréntesis.

## Medición de compilación

Se comparó el archivo completo con `.evaluar` y una copia temporal sin esa extensión. En la segunda se eliminó únicamente su definición y se sustituyeron las dos llamadas de la demostración por `Calculadora.calcular(...)`. El parser, el AST, la evaluación y los ejemplos avanzados permanecieron idénticos. Por tanto, se mide el cambio de sintaxis de la calculadora; no la eliminación de todas las extensiones de Scala.

Ambas variantes usaron Scala CLI/JDK/dependencias idénticos, `--server=false --jvm system --offline`, sin tests. Cada compilación recibió una copia en una carpeta temporal nueva, sin clases previas. Las dependencias ya estaban descargadas y se realizó una compilación de calentamiento por variante, excluida de los resultados. Se alternó el orden medido: con/sin, sin/con, con/sin. Un `Stopwatch` midió el tiempo de pared del proceso completo `java -jar ... compile`, incluido el arranque de Scala CLI y del compilador.

Equipo: Intel Core i5-12450H (12 procesadores lógicos). Todos los procesos terminaron con código **0**. Tiempos en segundos:

| Observación | Con `.evaluar` | Sin `.evaluar` |
| --- | ---: | ---: |
| Calentamiento (excluido) | 7,900 | 7,872 |
| 1 | 8,139 | 7,505 |
| 2 | 7,263 | 7,185 |
| 3 | 7,113 | 7,097 |
| Media de las tres mediciones | 7,505 | 7,262 |
| Mediana de las tres mediciones | 7,263 | 7,185 |

La diferencia observada entre medianas fue de **0,078 s**. Este experimento no permite separar el coste de la extensión de la variación del entorno.

Para reproducir el procedimiento en PowerShell usando el JAR temporal (no crea fuentes adicionales en el repositorio):

```powershell
$env:COURSIER_REPOSITORIES = 'https://repo.maven.apache.org/maven2'
$con = [IO.File]::ReadAllText((Join-Path $PWD 'Calculadora.scala')).Replace("`r`n", "`n")
$bloque = "extension (texto: String)`n  def evaluar: Either[String, Double] = Calculadora.calcular(texto)`n"
if (-not $con.Contains($bloque)) { throw 'No se encontró la extensión' }
$sin = $con.Replace($bloque, '').Replace('${texto.evaluar}', '${Calculadora.calcular(texto)}').Replace('${"5 + 3 * 2".evaluar}', '${Calculadora.calcular("5 + 3 * 2")}')
$raiz = Join-Path $env:TEMP ('calculadora-medicion-' + [guid]::NewGuid().ToString('N'))
$orden = @('con', 'sin', 'con', 'sin', 'sin', 'con', 'con', 'sin')
for ($i = 0; $i -lt $orden.Count; $i++) {
  $variante = $orden[$i]
  $carpeta = Join-Path $raiz "$i-$variante"
  New-Item -ItemType Directory -Path $carpeta -Force | Out-Null
  $fuente = Join-Path $carpeta 'Calculadora.scala'
  $contenido = if ($variante -eq 'con') { $con } else { $sin }
  [IO.File]::WriteAllText($fuente, $contenido, [Text.UTF8Encoding]::new($false))
  $reloj = [Diagnostics.Stopwatch]::StartNew()
  $salida = & java -jar "$env:TEMP\calculadora-scala-cli.jar" --power compile $fuente --server=false --jvm system --offline --suppress-outdated-dependency-warning 2>&1
  $codigo = $LASTEXITCODE
  $reloj.Stop()
  if ($codigo -ne 0) { $salida; throw 'Falló compilación' }
  "$i $variante $($reloj.Elapsed.TotalSeconds) s (descartar índices 0 y 1)"
}
```

Es necesario ejecutar primero el proyecto para llenar la caché de dependencias. `--offline` es una opción experimental de Scala CLI. En esta máquina también se estableció `JAVA_TOOL_OPTIONS` como se explica abajo, añadiendo `-Dfile.encoding=UTF-8` durante la medición.

**Limitaciones:** solo tres observaciones por variante en una máquina; cachés del sistema operativo calientes, carga del equipo sin controlar y procesos JVM nuevos en cada ejecución. Se mide el proceso completo, no exclusivamente el trabajo del compilador sobre la extensión. Las diferencias pequeñas no permiten atribuir un coste causal a `.evaluar` ni demostrar una mejora de rendimiento. No se midió velocidad de evaluación ni consumo de memoria.

## Contratiempos reales y decisiones

1. No se encontraron `scala` ni `scala-cli` en el PATH. Se descargó Scala CLI temporalmente, sin instalación global ni archivos de configuración de SBT.
2. La primera descarga desde el entorno restringido falló al conectar; se completó con acceso de red autorizado.
3. Java falló con `SSLHandshakeException: PKIX path building failed`, aunque PowerShell sí podía descargar. Inicialmente esto produjo un mensaje engañoso de que no se encontraba Scala 3.3.7. La compilación de diagnóstico con la versión predeterminada tampoco pudo descargar su POM; no llegó a compilar el proyecto con esa versión.
4. Forzar IPv4 no resolvió el fallo TLS. Además, el primer argumento `-Djava.net.preferIPv4Stack=true` sin comillas fue interpretado incorrectamente por PowerShell (`Could not find or load main class .net.preferIPv4Stack=true`). Citar el argumento corrigió ese intento, pero no la causa de red.
5. La solución fue usar los certificados confiables de Windows desde Java, conservando la validación TLS. Para esta sesión de PowerShell se usó:

   ```powershell
   $env:COURSIER_REPOSITORIES = 'https://repo.maven.apache.org/maven2'
   $env:JAVA_TOOL_OPTIONS = '-Djavax.net.ssl.trustStoreType=Windows-ROOT'
   ```

6. Algunas tildes aparecieron sustituidas en la captura de salida de procesos nativos de Windows, incluso al configurar UTF-8. Las pruebas de los mensajes con tildes pasaron; la salida incluida arriba normaliza su presentación. Los archivos fuente son UTF-8.
7. Tras resolver las descargas, la primera ejecución completa de las pruebas pasó sin errores de código. No se inventaron fallos de implementación.

## Alcance y límites

Solo se admiten las cuatro operaciones, negación y paréntesis. Los decimales requieren dígitos a ambos lados del punto (`0.5`); no se admiten `.5`, `5.`, coma decimal, notación científica, signo unario `+`, variables ni multiplicación implícita. Los errores del parser incluyen posición y su diagnóstico original, que puede estar en inglés.

Se usa `Double`, con sus límites de precisión y rango: puede haber redondeo y desbordamiento a infinito. No hay control adicional de desbordamiento ni protección contra agotamiento de pila en expresiones extremadamente profundas. El alcance es un taller con entradas pequeñas; no una calculadora de precisión arbitraria ni un servicio para entradas hostiles.

Scala CLI genera `.scala-build` y `.bsp` al ejecutar comandos; son archivos de trabajo de la herramienta, no parte de la implementación solicitada.

## Referencias

- [Implicit Classes](https://docs.scala-lang.org/overviews/core/implicit-classes.html): referencia de Scala 2; la propia documentación recomienda métodos de extensión para Scala 3.
- [Modelado funcional](https://docs.scala-lang.org/scala3/book/domain-modeling-fp.html): tipos algebraicos y enumeraciones.
- [Funciones de orden superior](https://docs.scala-lang.org/tour/higher-order-functions.html): funciones recibidas por combinadores y `foldLeft`.
- [Extractores](https://docs.scala-lang.org/tour/extractor-objects.html): descomposición mediante patrones.
- [scala-parser-combinators](https://github.com/scala/scala-parser-combinators): biblioteca de análisis sintáctico.
- [Type Classes](https://docs.scala-lang.org/scala3/book/ca-type-classes.html): capacidades mediante traits e instancias `given`.
- [Inline](https://docs.scala-lang.org/scala3/reference/metaprogramming/inline.html) y [macros con Quotes](https://docs.scala-lang.org/scala3/reference/metaprogramming/macros.html): diferencia entre las técnicas de metaprogramación.
