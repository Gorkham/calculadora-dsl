//> using scala "3.3.7"
//> using dep "org.scala-lang.modules::scala-parser-combinators:2.4.0"

import scala.util.parsing.combinator.RegexParsers

enum Expr:
  case Numero(valor: Double)
  case Negacion(expr: Expr)
  case Suma(izquierda: Expr, derecha: Expr)
  case Resta(izquierda: Expr, derecha: Expr)
  case Multiplicacion(izquierda: Expr, derecha: Expr)
  case Division(izquierda: Expr, derecha: Expr)

object Calculadora extends RegexParsers:
  import Expr.*

  private def numero: Parser[Expr] =
    "[0-9]+(\\.[0-9]+)?".r ^^ (texto => Numero(texto.toDouble))

  private def factor: Parser[Expr] =
    ("-" ~> factor ^^ (expr => Negacion(expr))) |
      ("(" ~> expresion <~ ")") | numero

  private def termino: Parser[Expr] =
    factor ~ rep(("*" | "/") ~ factor) ^^ {
      case primero ~ resto => resto.foldLeft(primero) {
        case (izq, "*" ~ der) => Multiplicacion(izq, der)
        case (izq, _ ~ der)   => Division(izq, der)
      }
    }

  private def expresion: Parser[Expr] =
    termino ~ rep(("+" | "-") ~ termino) ^^ {
      case primero ~ resto => resto.foldLeft(primero) {
        case (izq, "+" ~ der) => Suma(izq, der)
        case (izq, _ ~ der)   => Resta(izq, der)
      }
    }

  def analizar(texto: String): Either[String, Expr] =
    parseAll(expresion, texto) match
      case Success(ast, _) => Right(ast)
      case fallo: NoSuccess =>
        Left(s"Error sintáctico en ${fallo.next.pos.line}:${fallo.next.pos.column}: ${fallo.msg}")

  def evaluarAst(ast: Expr): Either[String, Double] = ast match
    case Numero(valor) => Right(valor)
    case Negacion(expr) => evaluarAst(expr).map(-_)
    case Suma(izq, der) =>
      for a <- evaluarAst(izq); b <- evaluarAst(der) yield a + b
    case Resta(izq, der) =>
      for a <- evaluarAst(izq); b <- evaluarAst(der) yield a - b
    case Multiplicacion(izq, der) =>
      for a <- evaluarAst(izq); b <- evaluarAst(der) yield a * b
    case Division(izq, der) =>
      for
        a <- evaluarAst(izq)
        b <- evaluarAst(der)
        resultado <- if b == 0.0 then Left("División por cero") else Right(a / b)
      yield resultado

  def calcular(texto: String): Either[String, Double] =
    analizar(texto).flatMap(evaluarAst)

extension (texto: String)
  def evaluar: Either[String, Double] = Calculadora.calcular(texto)

// Complemento independiente: solo los tipos con una instancia Suma admiten |+|.
object EjemplosAvanzados:
  trait Suma[A]:
    def sumar(a: A, b: A): A

  object Suma:
    given Suma[Int] with
      def sumar(a: Int, b: Int): Int = a + b

  extension [A](a: A)
    infix def |+|(b: A)(using suma: Suma[A]): A = suma.sumar(a, b)

  // Expansión inline con comprobación estática; no utiliza Quotes.
  inline def divisorConstante(inline valor: Double): Double =
    inline if valor == 0.0 then
      scala.compiletime.error("El divisor constante no puede ser cero")
    else valor

@main def demostracion(): Unit =
  List("5 + 3 * 2", "(5 + 3) * 2", "10 / 4", "-(5 + 3)", "10 / 0", "5 +").foreach {
    texto => println(s"$texto => ${texto.evaluar}")
  }
  println(s"AST: ${Calculadora.analizar("5 + 3 * 2")}")
  println(s"Tradicional: ${Calculadora.calcular("5 + 3 * 2")}")
  println(s"Extensión: ${"5 + 3 * 2".evaluar}")
  import EjemplosAvanzados.*
  println(s"Type Class: ${2 |+| 3}")
  println(s"Inline: ${10.0 / divisorConstante(4.0)}")
