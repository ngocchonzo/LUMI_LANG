package lumilang.errors;

import lumilang.antlr.LumiLangParser;
import org.antlr.v4.runtime.BaseErrorListener;
import org.antlr.v4.runtime.Parser;
import org.antlr.v4.runtime.Recognizer;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.RuleContext;
import org.antlr.v4.runtime.Token;

import java.util.ArrayList;
import java.util.List;

/** Converts lexer and parser errors to the shared, 1-based JSON error format. */
public final class LumiErrorListener extends BaseErrorListener {
    private final List<LumiError> errors = new ArrayList<>();

    @Override
    public void syntaxError(Recognizer<?, ?> recognizer, Object offendingSymbol,
                            int line, int charPositionInLine, String message,
                            RecognitionException exception) {
        errors.add(new LumiError("SYNTAX", Math.max(1, line),
                Math.max(1, charPositionInLine + 1),
                explain(recognizer, offendingSymbol, message)));
    }

    private static String explain(Recognizer<?, ?> recognizer, Object offendingSymbol,
                                  String originalMessage) {
        if (!(recognizer instanceof Parser parser) || !(offendingSymbol instanceof Token token)) {
            return originalMessage;
        }

        Token previous = parser.getTokenStream().LT(-1);
        if (token.getType() == LumiLangParser.SEMI && previous != null
                && previous.getType() == LumiLangParser.ASSIGN) {
            return "Expected an expression after '='.";
        }
        if (token.getType() == LumiLangParser.LBRACE) {
            if (previous != null && previous.getType() == LumiLangParser.REPEAT
                    && isInside(parser, LumiLangParser.RepeatStatementContext.class)) {
                return "Expected an expression after 'repeat'. Example: repeat 3 { ... }";
            }
            if (isInside(parser, LumiLangParser.IfStatementContext.class)
                    && parser.getExpectedTokens().contains(LumiLangParser.RPAREN)) {
                return "Expected ')' after if condition.";
            }
        }
        if (parser.getExpectedTokens().contains(LumiLangParser.SEMI)) {
            return "Expected ';' after statement.";
        }
        return originalMessage;
    }

    private static boolean isInside(Parser parser, Class<? extends RuleContext> type) {
        for (RuleContext context = parser.getContext(); context != null; context = context.getParent()) {
            if (type.isInstance(context)) return true;
        }
        return false;
    }

    public List<LumiError> getErrors() {
        return List.copyOf(errors);
    }
}
