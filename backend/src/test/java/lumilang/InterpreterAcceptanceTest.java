package lumilang;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class InterpreterAcceptanceTest {
    static Stream<Arguments> programs() {
        return Stream.of(
                arguments("let x = 1; set x = x + 2; say(x);", "3"),
                arguments("say((2 + 3) * 4 - 6 / 2);", "17"),
                arguments("say(2 + 3 * 4);", "14"),
                arguments("say(!false && 4 >= 4 && 1 < 2);", "true"),
                arguments("say(true || missing);", "true"),
                arguments("say(1 != \"1\");", "true"),
                arguments("say(-0 == 0);", "true"),
                arguments("if (false) {say(0);} else {say(1);}", "1"),
                arguments("repeat 0 {say(missing);} say(0);", "0"),
                arguments("if (true) {let x = \"ok\";} say(x);", "ok"),
                arguments("say(\"a\\\\nb\\tc\");", "a\\nb\tc"),
                arguments("say(100000000000000000000);", "1.0E20"));
    }

    @ParameterizedTest
    @MethodSource("programs")
    void runsValidProgram(String source, String expected) {
        var result = Main.run(source);
        assertTrue(result.success(), result.errors().toString());
        assertEquals(List.of(expected), result.output());
    }

    static Stream<Arguments> failures() {
        return Stream.of(
                arguments("say(y);", "SEMANTIC", 5),
                arguments("set y = 2;", "SEMANTIC", 5),
                arguments("let x = 2;", "SEMANTIC", 5),
                arguments("say(2 / 0);", "RUNTIME", 9),
                arguments("say(2 + true);", "RUNTIME", 9),
                arguments("if (1) {}", "RUNTIME", 5),
                arguments("repeat -1 {}", "RUNTIME", 8),
                arguments("repeat 0.5 {}", "RUNTIME", 8),
                arguments("repeat 1001 {}", "RUNTIME", 8),
                arguments("set x = " + "9".repeat(309) + ";", "RUNTIME", 9),
                arguments("set x = " + "9".repeat(200) + " * " + "9".repeat(200) + ";", "RUNTIME", 9));
    }

    @ParameterizedTest
    @MethodSource("failures")
    void stopsAtFirstError(String statement, String type, int column) {
        var result = Main.run("let x = 1; say(x);\n" + statement + "\nsay(99);");
        assertFalse(result.success());
        assertEquals(1, result.errors().size());
        var error = result.errors().get(0);
        assertEquals(type, error.type());
        assertEquals(2, error.line());
        assertEquals(column, error.column());
        assertFalse(error.message().isBlank());
        assertEquals(List.of("1"), result.output());
        assertEquals(Map.of("x", 1.0), result.variables());
        assertEquals(2, result.trace().size());
    }

    @Test
    void recordsVariableChangesAndTakenBranchesInOrder() {
        var result = Main.run("""
                let x = 0;
                repeat 2 {
                    set x = x + 1;
                    if (x > 1) { say(x); }
                    else if (x == 1) { say("first"); }
                }
                """);
        assertTrue(result.success(), result.errors().toString());
        assertEquals(List.of("first", "2"), result.output());
        assertEquals(Map.of("x", 2.0), result.variables());
        var trace = result.trace();
        assertEquals(List.of(1, 2, 3, 4, 5, 5, 3, 4, 4),
                trace.stream().map(step -> step.line()).toList());
        for (int i = 0; i < trace.size(); i++) assertEquals(i + 1, trace.get(i).step());
        assertEquals(Map.of("x", 0.0), trace.get(0).variables());
        assertEquals(List.of("first"), trace.get(5).output());
    }

    @Test
    void enforcesStatementBudgetAcrossElseIfBranches() {
        String prefix = "repeat 997 {if (false) {}}\nif (false) {} else if (true) {}";
        assertTrue(Main.run(prefix).success());
        var result = Main.run(prefix + "\nsay(1);");
        assertFalse(result.success());
        assertEquals(1000, result.trace().size());
        assertEquals("RUNTIME", result.errors().get(0).type());
        assertEquals(3, result.errors().get(0).line());
        assertTrue(result.output().isEmpty());
    }
}
