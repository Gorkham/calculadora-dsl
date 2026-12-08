//> using test.dep "org.scalameta::munit:1.2.1"

import scala.compiletime.testing.{typeChecks, typeCheckErrors}

class CalculadoraTest extends munit.FunSuite:
  import Expr.*

  List(
    "5 + 3" -> 8.0, "5 - 3" -> 2.0, "5 * 3" -> 15.0, "10 / 4" -> 2.5,
    "5 + 3 * 2" -> 11.0, "2 * 3 + 4" -> 10.0,
    "10 - 3 - 2" -> 5.0, "20 / 2 / 5" -> 2.0,
    "8 / 2 * 3" -> 12.0, "8 - 2 + 3" -> 9.0,
    "(5 + 3) * 2" -> 16.0, "((2 + 3) * (4 - 1))" -> 15.0,
    "-5" -> -5.0, "-(5 + 3)" -> -8.0, "2 * -3" -> -6.0,
    "1--2" -> 3.0, "--2" -> 2.0, "1.5 + 2.25" -> 3.75,
    " \t2 +\n3 " -> 5.0
  ).foreach { (texto, esperado) =>
    test(s"evalúa $texto") {
      assertEquals(texto.evaluar, Right(esperado))
      assertEquals(Calculadora.calcular(texto), texto.evaluar)
    }
  }

  test("AST con precedencia") {
    assertEquals(Calculadora.analizar("5 + 3 * 2"),
      Right(Suma(Numero(5), Multiplicacion(Numero(3), Numero(2)))))
  }
  test("AST con asociatividad izquierda") {
    assertEquals(Calculadora.analizar("10 - 3 - 2"),
      Right(Resta(Resta(Numero(10), Numero(3)), Numero(2))))
  }
  test("AST con negación y paréntesis") {
    assertEquals(Calculadora.analizar("-(5 + 3)"),
      Right(Negacion(Suma(Numero(5), Numero(3)))))
  }

  List("10 / 0", "10 / (3 - 3)", "10 / -0.0", "1 + 2 / 0").foreach { texto =>
    test(s"detecta división por cero: $texto") {
      assertEquals(texto.evaluar, Left("División por cero"))
    }
  }

  List("5 +", "* 2", "(2 + 3", "2 + 3)", "2 3", "2abc", "1..2", "()", "", " \n\t").foreach { texto =>
    test(s"rechaza entrada incorrecta: '$texto'") {
      assert(texto.evaluar.left.exists(_.startsWith("Error sintáctico en ")))
    }
  }

  test("Type Class: Int aceptado y String rechazado por el compilador") {
    import EjemplosAvanzados.*
    assertEquals(2 |+| 3, 5)
    assert(typeChecks("import EjemplosAvanzados.*; 2 |+| 3"))
    val errores = typeCheckErrors("import EjemplosAvanzados.*; \"a\" |+| \"b\"")
    assert(errores.nonEmpty)
    assert(errores.exists(_.message.contains("Suma[String]")))
  }

  test("inline: constante válida y cero rechazado en compilación") {
    assertEquals(EjemplosAvanzados.divisorConstante(4.0), 4.0)
    val errores = typeCheckErrors("EjemplosAvanzados.divisorConstante(0.0)")
    assert(errores.exists(_.message.contains("El divisor constante no puede ser cero")))
  }
