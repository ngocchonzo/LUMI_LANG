# Parser Context handoff for Member 2

This note documents the ANTLR contexts generated from `backend/src/main/antlr4/lumilang/antlr/LumiLang.g4`. The generated Java API is under package `lumilang.antlr`; rebuild it with `cd backend && mvn generate-sources`.

## How the interpreter receives a parse tree

```java
LumiLangLexer lexer = new LumiLangLexer(CharStreams.fromString(source));
LumiLangParser parser = new LumiLangParser(new CommonTokenStream(lexer));
LumiLangParser.ProgramContext program = parser.program();
new LumiInterpreter(source).visit(program);
```

`program()` returns the root `ProgramContext`. The Visitor dispatches each context to its matching `visit...` method. `LumiInterpreter` already extends `LumiLangBaseVisitor<Object>` and is an example of this integration.

## Statement contexts

The `statement` rule uses labeled alternatives. ANTLR generates these named subclasses; in Java, use the exact generated names.

| Grammar form | Generated context / visitor | Useful accessors |
| --- | --- | --- |
| `program : statement* EOF` | `ProgramContext` / `visitProgram` | `ctx.statement()` returns all top-level statements. |
| `variableDeclaration SEMI # variableDeclarationStatement` | `VariableDeclarationStatementContext` / `visitVariableDeclarationStatement` | `ctx.variableDeclaration()`; then `IDENTIFIER()`, `expression()`. |
| `assignment SEMI # assignmentStatement` | `AssignmentStatementContext` / `visitAssignmentStatement` | `ctx.assignment()`; then `IDENTIFIER()`, `expression()`. |
| `sayStatement SEMI # sayStatementOnly` | `SayStatementOnlyContext` / `visitSayStatementOnly` | `ctx.sayStatement().expression()`. |
| `ifStatement # ifStatementOnly` | `IfStatementOnlyContext` / `visitIfStatementOnly` | `ctx.ifStatement()`. |
| `repeatStatement # repeatStatementOnly` | `RepeatStatementOnlyContext` / `visitRepeatStatementOnly` | `ctx.repeatStatement()`. |
| `ifStatement` | `IfStatementContext` / `visitIfStatement` | `expression()` is the condition; `block(0)` is the if body; if present, `block(1)` is the else body; `ifStatement()` is nested else-if. |
| `repeatStatement` | `RepeatStatementContext` / `visitRepeatStatement` | `expression()` is the repeat count; `block()` is the body. |
| `block : LBRACE statement* RBRACE` | `BlockContext` / `visitBlock` | `ctx.statement()` returns statements in source order. |

`block()` returns a list when a rule can contain multiple blocks, as in `ifStatement`. Check `ctx.block().size()` before reading `block(1)`.

## Expression contexts

Binary-precedence contexts keep operands in source order. Repeated-operator rules expose operand lists. The operator is the terminal child between operands; for example, use `ctx.getChild(2 * i - 1).getText()`.

| Rule/context | Operand accessors | Operators |
| --- | --- | --- |
| `ExpressionContext` | `logicalOr()` | — |
| `LogicalOrContext` | `logicalAnd()` list | `OR` |
| `LogicalAndContext` | `equality()` list | `AND` |
| `EqualityContext` | `comparison()` list | `EQUAL`, `NOT_EQUAL` |
| `ComparisonContext` | `additive()` list, at most 2 operands | `GREATER`, `GREATER_EQUAL`, `LESS`, `LESS_EQUAL` |
| `AdditiveContext` | `multiplicative()` list | `PLUS`, `MINUS` |
| `MultiplicativeContext` | `unary()` list | `STAR`, `SLASH` |
| `UnaryContext` | Either `primary()` or recursive `unary()` | `NOT`, `MINUS` |
| `PrimaryContext` | One of `NUMBER()`, `STRING()`, `TRUE()`, `FALSE()`, `IDENTIFIER()`, or nested `expression()` | — |

From lowest to highest precedence: `||`, `&&`, equality, comparison, addition/subtraction, multiplication/division, unary, primary. Repeated operators at a level are evaluated left to right. The comparison rule permits no more than one relational operator; `1 < 2 < 3` is a syntax error.

## Token text and source locations

- Read variable names and literal text with `terminalNode.getText()`.
- For semantic errors, pass the relevant token's `getSymbol()` to the existing error helpers. The token exposes `getLine()` (1-based) and `getCharPositionInLine()` (0-based).
- `ctx.getStart()` gives the first token of a rule. `ctx.getStop()` gives its final token after a successful parse.
- Syntax errors are collected before interpretation; do not execute a parse tree when the shared `LumiErrorListener` has errors.

## Small visitor examples

Declaration:

```java
@Override
public Object visitVariableDeclarationStatement(
        LumiLangParser.VariableDeclarationStatementContext ctx) {
    var declaration = ctx.variableDeclaration();
    Object value = visit(declaration.expression());
    String name = declaration.IDENTIFIER().getText();
    environment.declare(name, value, declaration.IDENTIFIER().getSymbol());
    return null;
}
```

An if/else visitor must check whether the else alternative is a block or nested if:

```java
if (condition) {
    visit(ctx.block(0));
} else if (ctx.ELSE() != null) {
    if (ctx.block().size() > 1) {
        visit(ctx.block(1));
    } else if (ctx.ifStatement() != null) {
        visit(ctx.ifStatement());
    }
}
```

This handoff describes the generated API and its shape. `backend/target/generated-sources/` is build output and ignored by Git; the grammar and this note are the files to review and commit.
