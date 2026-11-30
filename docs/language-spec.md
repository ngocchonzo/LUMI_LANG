# LumiLang language specification (MVP)

This document defines the source syntax and basic behavior agreed for the LumiLang MVP. It describes the current implementation in `backend/src/main/antlr4/lumilang/antlr/LumiLang.g4` and the Java interpreter. The grammar is the executable source of truth if the language changes.

## 1. Program and lexical rules

- A `.lumi` program is zero or more statements followed by the end of the file. Statements run from top to bottom.
- Keywords are lowercase and case-sensitive: `let`, `set`, `say`, `if`, `else`, `repeat`, `true`, `false`.
- An identifier starts with an ASCII letter or `_`, followed by ASCII letters, digits, or `_`. Keywords cannot be identifiers. Examples: `score`, `_count2`; invalid: `2count`.
- A number is one or more digits, optionally followed by `.` and one or more digits: `12`, `0`, `3.5`. Negative values use unary `-`, for example `-3`; `.5` and `3.` are not number literals.
- A string is enclosed in double quotes, for example `"Hello"`. It cannot contain an unescaped line break or an unescaped double quote. Supported escapes represent a newline, carriage return, tab, double quote, and backslash.
- Spaces, tabs, and line breaks separate tokens and otherwise have no syntactic meaning. `//` starts a comment through the end of its line.
- `let`, `set`, and `say` statements end in `;`. Blocks use `{` and `}`; `if` and `repeat` do not take a trailing semicolon.

### Token reference

| Token in `LumiLang.g4` | Source spelling | Notes |
| --- | --- | --- |
| `LET`, `SET`, `SAY`, `IF`, `ELSE`, `REPEAT` | `let`, `set`, `say`, `if`, `else`, `repeat` | Reserved statement keywords, case-sensitive. |
| `TRUE`, `FALSE` | `true`, `false` | Boolean literals, also reserved words. |
| `IDENTIFIER` | ASCII letter or `_`, then zero or more ASCII letters, digits, or `_` | Examples: `score`, `_count2`. The ANTLR token is named `IDENTIFIER`, not `ID`, so generated parser contexts expose `IDENTIFIER()`. |
| `NUMBER` | `[0-9]+ ('.' [0-9]+)?` | Integers and decimal literals, including `007` and `0.5`; a leading minus is a separate `MINUS` token. |
| `STRING` | Double-quoted text | Supported backslash escapes: `\n`, `\r`, `\t`, `\"`, and `\\`. An unknown escape such as `\q` is invalid. |
| `ASSIGN`, `EQUAL`, `NOT_EQUAL` | `=`, `==`, `!=` | Assignment and equality are distinct tokens. |
| `GREATER`, `GREATER_EQUAL`, `LESS`, `LESS_EQUAL` | `>`, `>=`, `<`, `<=` | Numeric comparisons. |
| `AND`, `OR`, `NOT` | `&&`, `||`, `!` | Boolean operators. |
| `PLUS`, `MINUS`, `STAR`, `SLASH` | `+`, `-`, `*`, `/` | Arithmetic operators. |
| `LPAREN`, `RPAREN`, `LBRACE`, `RBRACE`, `SEMI` | `(`, `)`, `{`, `}`, `;` | Expression grouping and statement punctuation. |
| `LINE_COMMENT`, `WS` | `//` to end of line; spaces, tabs, newlines | Skipped by the lexer, so the parser does not see these tokens. |

ANTLR chooses the longest matching token: `==` is one `EQUAL`, not two `ASSIGN` tokens. If matches have the same length, rule order matters: keyword rules appear before `IDENTIFIER`, making `let` reserved while `letter` is an identifier.

## 2. Statements

The notation `expression` means a number, string, Boolean, variable reference, parenthesized expression, or a supported operator expression. `statement*` means zero or more statements.

| Statement | Form | Behavior |
| --- | --- | --- |
| Declaration | `let name = expression;` | Evaluate the expression and create `name` in the global environment. Redeclaration is a semantic error. |
| Assignment | `set name = expression;` | Evaluate the expression and replace an existing variable's value. An unknown name is a semantic error. |
| Output | `say(expression);` | Evaluate the expression and append one displayed value to output. |
| Conditional | `if (expression) { statement* }` with optional `else { statement* }` or `else if (...) { ... }` | Evaluate a Boolean condition and execute one selected branch. An absent `else` does nothing when the condition is false. |
| Counted loop | `repeat expression { statement* }` | Evaluate the count once and execute the block that many times. It must be a whole Number from 0 through 1,000. |

Blocks may contain any of these statements, including nested `if` and `repeat`. Empty blocks are allowed. The MVP has one global variable environment: a block does not create a local scope. A variable declared in an executed block remains available afterward; declaring that name again anywhere is an error. An `if` condition must be Boolean, and an invalid `repeat` count is a runtime error. The interpreter stops after 1,000 executed statements per run, including `if` and `repeat` entries.

## 3. Expressions needed by these statements

The MVP supports Number, String, and Boolean values; variable references; parentheses; numeric `+`, `-`, `*`, `/`; numeric `<`, `<=`, `>`, `>=`; equality `==`, `!=`; Boolean `&&`, `||`, `!`; and unary numeric `-`. `+` only adds numbers; it does not concatenate strings. `==` and `!=` compare both type and value. `&&` and `||` short-circuit. Division by zero and invalid operand types are runtime errors.

The expression rules in `LumiLang.g4` go from the lowest precedence (`logicalOr`) to the highest (`primary`). Each level uses the next, tighter level as its operand:

| Precedence (highest first) | Grammar rule | Operators or forms | Grouping |
| --- | --- | --- | --- |
| 1 | `primary` | Literals, identifiers, `(expression)` | Parentheses override normal precedence. |
| 2 | `unary` | Prefix `!` and `-` | Right to left: `!!ready` means `!(!ready)`. |
| 3 | `multiplicative` | `*`, `/` | Left to right. |
| 4 | `additive` | `+`, `-` | Left to right. |
| 5 | `comparison` | `<`, `<=`, `>`, `>=` | One comparison per expression level. |
| 6 | `equality` | `==`, `!=` | Left to right. |
| 7 | `logicalAnd` | `&&` | Left to right; skip the right operand when the left is false. |
| 8 | `logicalOr` | `||` | Left to right; skip the right operand when the left is true. |

Examples: `1 + 2 * 3` is `1 + (2 * 3)` and evaluates to `7`; `(1 + 2) * 3` evaluates to `9`; `10 - 3 - 2` is `(10 - 3) - 2` and evaluates to `5`; `1 + 2 * 3 > 6 && !false` evaluates to `true`. A chain such as `1 < 2 < 3` is invalid syntax; write `(1 < 2) && (2 < 3)`.

## 4. Examples

```lumi
let score = 70;
let bonus = 15;
set score = score + bonus;
say(score);

if (score >= 80) {
    say("Passed!");
} else {
    say("Keep learning!");
}

repeat 3 {
    say("Hello LumiLang");
}
```

Output, in order: `85`, `Passed!`, then `Hello LumiLang` three times.

Invalid source examples (syntax errors):

```lumi
let score = ;            // missing expression
say(score)               // missing semicolon
if (true { say(1); }    // missing closing parenthesis
repeat { say(1); }      // missing count expression
```

These examples show separate mistakes, not one program to run together. `say(unknown);` is syntactically valid but produces a semantic error when executed. `if (1) { say(1); }` is syntactically valid but produces a runtime type error.

## 5. Boundary with other team modules

The ANTLR parser accepts syntactically well-formed programs and produces a parse tree. It does not decide whether a variable exists or whether an expression has the required runtime type. Member 2's visitor evaluates the tree and applies those rules. Syntax errors belong to the lexer/parser error listener; their reported source line and column use 1-based indexes in the backend JSON contract.
