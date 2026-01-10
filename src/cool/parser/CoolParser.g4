parser grammar CoolParser;

options {
    tokenVocab = CoolLexer;
}

@header{
    package cool.parser;
}

program
    :   (classes+=class SEMI)+ EOF
    ;

class
    :   CLASS type=TYPE (INHERITS parent=TYPE)? LBRACE (features+=feature SEMI)* RBRACE
    ;

feature
    :   name=ID LPAREN (formals+=formal (COMMA formals+=formal)*)? RPAREN COLON type=TYPE
            LBRACE body=expr RBRACE                     # methodDef
    |   name=ID COLON type=TYPE (ASSIGN init=expr)?     # attrDef
    ;

formal
    :   name=ID COLON type=TYPE
    ;

local
    :   name=ID COLON type=TYPE (ASSIGN init=expr)?
    ;

branch
    :   name=ID COLON type=TYPE ARROW body=expr SEMI
    ;

expr
    :   caller=expr (AT type=TYPE)? DOT methodName=ID LPAREN (args+=expr (COMMA args+=expr)*)? RPAREN   # explicitCall
    |   methodName=ID LPAREN (args+=expr (COMMA args+=expr)*)? RPAREN                                   # implicitCall
    |   NEW type=TYPE                                                                                   # newType
    |   TILDE e=expr                                                                                    # unaryMinus
    |   ISVOID e=expr                                                                                   # isvoid
    |   left=expr op=(MULT | DIV) right=expr                                                            # arithmetic
    |   left=expr op=(PLUS | MINUS) right=expr                                                          # arithmetic
    |   left=expr op=(LE | LT | EQUALS) right=expr                                                      # relational
    |   NOT e=expr                                                                                      # notExpr
    |   IF cond=expr THEN thenBranch=expr ELSE elseBranch=expr FI                                       # if
    |   WHILE cond=expr LOOP body=expr POOL                                                             # while
    |   LET defs+=local (COMMA defs+=local)* IN body=expr                                               # let
    |   CASE cond=expr OF (branches+=branch)+ ESAC                                                      # case
    |   name=ID ASSIGN value=expr                                                                       # assign
    |   ID                                                                                              # id
    |   INT                                                                                             # int
    |   STRING                                                                                          # string
    |   BOOL                                                                                            # bool
    |   LPAREN e=expr RPAREN                                                                            # paren
    |   LBRACE (exprs+=expr SEMI)+ RBRACE                                                               # blockExpr
    ;
