lexer grammar CoolLexer;

@header{
    package cool.lexer;
}

tokens { ERROR }

@members{    
    private void raiseError(String msg) {
        setText(msg);
        setType(ERROR);
    }
}

// Keywords
CLASS : 'class' ;
ELSE : 'else' ;
FI : 'fi' ;
IF : 'if' ;
IN : 'in' ;
INHERITS : 'inherits' ;
ISVOID : 'isvoid' ;
LET : 'let' ;
LOOP : 'loop' ;
POOL : 'pool' ;
THEN : 'then' ;
WHILE : 'while' ;
CASE : 'case' ;
ESAC : 'esac' ;
NEW : 'new' ;
OF : 'of' ;
NOT : 'not' ;
BOOL : 'true' | 'false';

// Helpers
fragment LOWERCASE : [a-z] ;
fragment UPPERCASE : [A-Z] ;
fragment LETTER : LOWERCASE | UPPERCASE ;
fragment DIGIT : [0-9] ;
fragment ID_CHAR : LETTER | DIGIT | '_' ;

// Identifiers
TYPE : 'Object' | 'IO' | 'Int' | 'String' | 'Bool' | 'SELF_TYPE' | UPPERCASE ID_CHAR* ;
ID : 'self' | LOWERCASE ID_CHAR* ;

// Integer constants
INT : DIGIT+ ;

// String constants
STRING : '"' ('\\' [\\"\t\b\f\n\r]  // Allowed escapes
               | '\\' NEW_LINE      // Line continuation
               | ~[\n"] ) *
    ('"' {
        var rawText = getText().substring(1, getText().length() - 1);
        var correctedText = rawText.replace("\\b", "\b")
                                   .replace("\\t", "\t")
                                   .replace("\\n", "\n")
                                   .replace("\\f", "\f")
                                   .replaceAll("\\\\\\r?\\n", "\n")
                                   .replaceAll("\\\\(.)", "$1");
        if (correctedText.contains("\0")) {
            raiseError("String contains null character");
            break;
        }

        if (correctedText.length() > 1024) {
            raiseError("String constant too long");
            break;
        }

        setText(correctedText);
    }
    | EOF { raiseError("EOF in string constant"); }
    | '\r'? '\n' { raiseError("Unterminated string constant"); }
) ;

// Symbols
LBRACE : '{' ;
RBRACE : '}' ;
LPAREN : '(' ;
RPAREN : ')' ;
SEMI : ';' ;
COMMA : ',' ;
DOT : '.' ;
AT : '@' ;
COLON : ':' ;
ASSIGN : '<-' ;
PLUS : '+' ;
MINUS : '-' ;
MULT : '*' ;
DIV : '/' ;
LT : '<' ;
LE : '<=' ;
EQUALS : '=' ;
TILDE : '~' ;
ARROW : '=>' ;

// Comments
fragment NEW_LINE : '\r'? '\n' ;

LINE_COMMENT : '--' .*? (NEW_LINE | EOF) -> skip ;

BLOCK_COMMENT
    : '(*' (BLOCK_COMMENT | .)*? ('*)' { skip(); } | EOF { raiseError("EOF in comment"); })
    | '*)' { raiseError("Unmatched *)"); };

// Whitespace
WS : [ \n\f\r\t]+ -> skip ;

// Invalid characters
INVALID_CHAR : . { raiseError("Invalid character: " + getText()); } ;
