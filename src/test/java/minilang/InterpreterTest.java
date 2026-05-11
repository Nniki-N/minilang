package minilang;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class InterpreterTest {

    private Map<String, Object> run(final String source) {
        final List<Token> tokens = new Lexer(source).tokenize();
        final Node.Program program = new Parser(tokens).parse();
        return new Interpreter().run(program);
    }

    private double num(final Map<String, Object> vars, final String name) {
        return (Double) vars.get(name);
    }

    private boolean bool(final Map<String, Object> vars, final String name) {
        return (Boolean) vars.get(name);
    }

    @Nested
    class SpecSamples {

        @Test
        void sample1_arithmeticExpression() {
            final var vars = run("""
                    x = 2
                    y = (x + 2) * 2
                    """);

            assertEquals(2.0, num(vars, "x"));
            assertEquals(8.0, num(vars, "y"));
        }

        @Test
        void sample2_ifElse() {
            final var vars = run("""
                    x = 20
                    if x > 10 then y = 100 else y = 0
                    """);

            assertEquals(20.0, num(vars, "x"));
            assertEquals(100.0, num(vars, "y"));
        }

        @Test
        void sample3_whileWithIfElse() {
            final var vars = run("""
                    x = 0
                    y = 0
                    while x < 3 do if x == 1 then y = 10 else y = y + 1, x = x + 1
                    """);

            assertEquals(3.0, num(vars, "x"));
            assertEquals(11.0, num(vars, "y"));
        }

        @Test
        void sample4_functionCall() {
            final var vars = run("""
                    fun add(a, b) { return a + b }
                    four = add(2, 2)
                    """);

            assertEquals(4.0, num(vars, "four"));
        }

        @Test
        void sample5_recursiveFactorial() {
            final var vars = run("""
                    fun fact_rec(n) { if n <= 0 then return 1 else return n*fact_rec(n-1) }
                    a = fact_rec(5)
                    """);

            assertEquals(120.0, num(vars, "a"));
        }

        @Test
        void sample6_iterativeFactorial() {
            final var vars = run("""
                    fun fact_iter(n) { r = 1, while true do if n == 0 then return r else r = r * n, n = n - 1 }
                    b = fact_iter(5)
                    """);

            assertEquals(120.0, num(vars, "b"));
        }
    }

    @Nested
    class ArithmeticOperators {

        @Test
        void addition() {
            assertEquals(7.0, num(run("x = 3 + 4"), "x"));
        }

        @Test
        void subtraction() {
            assertEquals(1.0, num(run("x = 4 - 3"), "x"));
        }

        @Test
        void multiplication() {
            assertEquals(12.0, num(run("x = 3 * 4"), "x"));
        }

        @Test
        void division() {
            assertEquals(2.5, num(run("x = 5 / 2"), "x"));
        }

        @Test
        void modulo() {
            assertEquals(1.0, num(run("x = 10 % 3"), "x"));
        }

        @Test
        void unaryMinus() {
            assertEquals(-5.0, num(run("x = -5"), "x"));
        }

        @Test
        void operatorPrecedenceMultiplicationBeforeAddition() {
            assertEquals(11.0, num(run("x = 3 + 4 * 2"), "x"));
        }

        @Test
        void parenthesesOverridePrecedence() {
            assertEquals(14.0, num(run("x = (3 + 4) * 2"), "x"));
        }

        @Test
        void nestedArithmetic() {
            assertEquals(10.0, num(run("x = (2 + 3) * (4 - 2)"), "x"));
        }

        @Test
        void divisionByZeroThrows() {
            assertThrows(LangException.class, () -> run("x = 1 / 0"));
        }
    }

    @Nested
    class ComparisonOperators {

        @Test
        void equalTrue() {
            final var vars = run("x = 1 == 1");
            assertTrue(bool(vars, "x"));
        }

        @Test
        void equalFalse() {
            final var vars = run("x = 1 == 2");
            assertFalse(bool(vars, "x"));
        }

        @Test
        void notEqual() {
            final var vars = run("x = 1 != 2");
            assertTrue(bool(vars, "x"));
        }

        @Test
        void lessThan() {
            final var vars = run("x = 1 < 2");
            assertTrue(bool(vars, "x"));
        }

        @Test
        void lessThanOrEqual() {
            final var vars = run("x = 2 <= 2");
            assertTrue(bool(vars, "x"));
        }

        @Test
        void greaterThan() {
            final var vars = run("x = 3 > 2");
            assertTrue(bool(vars, "x"));
        }

        @Test
        void greaterThanOrEqual() {
            final var vars = run("x = 3 >= 3");
            assertTrue(bool(vars, "x"));
        }
    }

    @Nested
    class LogicalOperators {

        @Test
        void andBothTrue() {
            assertTrue(bool(run("x = true && true"), "x"));
        }

        @Test
        void andOneFalse() {
            assertFalse(bool(run("x = true && false"), "x"));
        }

        @Test
        void orOneTrue() {
            assertTrue(bool(run("x = false || true"), "x"));
        }

        @Test
        void orBothFalse() {
            assertFalse(bool(run("x = false || false"), "x"));
        }

        @Test
        void notTrue() {
            assertFalse(bool(run("x = !true"), "x"));
        }

        @Test
        void notFalse() {
            assertTrue(bool(run("x = !false"), "x"));
        }
    }

    @Nested
    class IfElseStatements {

        @Test
        void ifTrueCondition() {
            assertEquals(100.0, num(run("if true then x = 100 else x = 0"), "x"));
        }

        @Test
        void ifFalseConditionTakesElse() {
            assertEquals(0.0, num(run("if false then x = 100 else x = 0"), "x"));
        }

        @Test
        void ifWithoutElseDoesNotAssignOnFalse() {
            final var vars = run("if false then x = 1");
            assertNull(vars.get("x"));
        }

        @Test
        void ifElseOnSeparateLines() {
            final var vars = run("""
                    x = 5
                    if x > 10 then
                        y = 100
                    else
                        y = 0
                    """);

            assertEquals(0.0, num(vars, "y"));
        }

        @Test
        void ifWithBraces() {
            final var vars = run("""
                    x = 15
                    if x > 10 then {
                        y = 100
                        z = 200
                    } else {
                        y = 0
                        z = 0
                    }
                    """);

            assertEquals(100.0, num(vars, "y"));
            assertEquals(200.0, num(vars, "z"));
        }

        @Test
        void nestedIf() {
            final var vars = run("""
                    x = 5
                    if x > 0 then if x > 3 then y = 1 else y = 2 else y = 3
                    """);

            assertEquals(1.0, num(vars, "y"));
        }
    }

    @Nested
    class WhileLoops {

        @Test
        void basicCountingLoop() {
            final var vars = run("""
                    x = 0
                    while x < 5 do x = x + 1
                    """);

            assertEquals(5.0, num(vars, "x"));
        }

        @Test
        void sumWithLoop() {
            final var vars = run("""
                    i = 1
                    s = 0
                    while i <= 10 do s = s + i, i = i + 1
                    """);

            assertEquals(55.0, num(vars, "s"));
        }

        @Test
        void loopWithBraces() {
            final var vars = run("""
                    x = 0
                    y = 0
                    while x < 3 do {
                        y = y + x
                        x = x + 1
                    }
                    """);

            assertEquals(3.0, num(vars, "x"));
            assertEquals(3.0, num(vars, "y"));
        }

        @Test
        void loopBodySkippedWhenConditionInitiallyFalse() {
            final var vars = run("""
                    x = 10
                    while x < 0 do x = x - 1
                    """);

            assertEquals(10.0, num(vars, "x"));
        }
    }

    @Nested
    class Functions {

        @Test
        void simpleReturn() {
            assertEquals(9.0, num(run("""
                    fun square(n) { return n * n }
                    x = square(3)
                    """), "x"));
        }

        @Test
        void multipleParameters() {
            assertEquals(7.0, num(run("""
                    fun add(a, b) { return a + b }
                    x = add(3, 4)
                    """), "x"));
        }

        @Test
        void nestedFunctionCalls() {
            assertEquals(12.0, num(run("""
                    fun double(x) { return x * 2 }
                    fun quad(x)   { return double(double(x)) }
                    r = quad(3)
                    """), "r"));
        }

        @Test
        void recursion() {
            assertEquals(55.0, num(run("""
                    fun fib(n) { if n <= 1 then return n else return fib(n-1) + fib(n-2) }
                    f = fib(10)
                    """), "f"));
        }

        @Test
        void wrongArgCountThrows() {
            assertThrows(LangException.class, () -> run("""
                    fun add(a, b) { return a + b }
                    x = add(1)
                    """));
        }

        @Test
        void undefinedFunctionThrows() {
            assertThrows(LangException.class, () -> run("x = noSuchFun(1)"));
        }

        @Test
        void localVarsDoNotLeakToGlobal() {
            final var vars = run("""
                    fun compute(n) { local = n * 2, return local }
                    result = compute(5)
                    """);

            assertEquals(10.0, num(vars, "result"));
            assertNull(vars.get("local"));
        }
    }

    @Nested
    class Variables {

        @Test
        void undefinedVariableThrows() {
            assertThrows(LangException.class, () -> run("x = y + 1"));
        }

        @Test
        void declarationOrderIsPreserved() {
            final var vars = run("""
                    z = 3
                    a = 1
                    m = 2
                    """);

            assertEquals(List.of("z", "a", "m"), List.copyOf(vars.keySet()));
        }

        @Test
        void variableReassignment() {
            final var vars = run("""
                    x = 1
                    x = 2
                    x = 3
                    """);

            assertEquals(3.0, num(vars, "x"));
        }
    }

    @Nested
    class OutputFormatting {

        @Test
        void wholeNumberPrintedWithoutDecimal() {
            assertEquals("42", Interpreter.format(42.0));
        }

        @Test
        void negativeWholeNumber() {
            assertEquals("-7", Interpreter.format(-7.0));
        }

        @Test
        void decimalNumberRetainsDecimalPoint() {
            assertEquals("3.14", Interpreter.format(3.14));
        }

        @Test
        void trueFormattedAsString() {
            assertEquals("true", Interpreter.format(true));
        }

        @Test
        void falseFormattedAsString() {
            assertEquals("false", Interpreter.format(false));
        }
    }
}
