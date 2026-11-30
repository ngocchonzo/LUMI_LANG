# LumiLang sample programs

Run a sample from the repository root after building `backend/target/lumilang-backend.jar`:

```sh
java -jar backend/target/lumilang-backend.jar < examples/valid/arithmetic.lumi
```

The backend returns JSON. `output` below lists the strings produced by `say` in order. A syntax example should return `success: false` with an error of type `SYNTAX` and 1-based `line` and `column`.

## Valid syntax and execution (10 programs)

| File | What it demonstrates | Expected output |
| --- | --- | --- |
| `valid/score.lumi` | Variables, update, if/else, repeat | `Final score:`, `85`, `Excellent!`, `Learning LumiLang` three times |
| `valid/literals.lumi` | Number, String, Boolean | `0`, `Lumi`, `true` |
| `valid/assignment.lumi` | `let` then `set` | `7` |
| `valid/arithmetic.lumi` | Arithmetic precedence and parentheses | `14`, `20`, `3` |
| `valid/comparison.lumi` | Relational and equality operators | `true`, `true`, `false`, `true`, `true`, `true` |
| `valid/logic.lumi` | `!`, `&&`, `||` | `true`, `true`, `true` |
| `valid/if-else.lumi` | False branch | `Try again` |
| `valid/else-if.lumi` | Chained conditional | `Passed` |
| `valid/repeat.lumi` | Three repetitions with an update | `3` |
| `valid/comments-and-strings.lumi` | Ignored comment and string escapes | A string with a newline, then `A quote: "` |

## Invalid syntax (10 programs)

| File | Intended syntax error |
| --- | --- |
| `invalid/syntax-error.lumi` | Missing expression after `=` |
| `invalid/missing-semicolon.lumi` | Missing `;` before the next statement |
| `invalid/missing-identifier.lumi` | Missing name after `let` |
| `invalid/missing-equals.lumi` | Missing `=` in a declaration |
| `invalid/missing-if-parenthesis.lumi` | Missing `)` before the if block |
| `invalid/missing-repeat-count.lumi` | Missing count expression after `repeat` |
| `invalid/unclosed-block.lumi` | Missing closing `}` |
| `invalid/unknown-escape.lumi` | Unsupported string escape |
| `invalid/chained-comparison.lumi` | Chained relational operators |
| `invalid/empty-say.lumi` | Missing argument to `say` |

`invalid/undefined-variable.lumi` is an additional **semantic** error example: its syntax is valid, but the variable was never declared. It does not count toward the 10 syntax errors above.
