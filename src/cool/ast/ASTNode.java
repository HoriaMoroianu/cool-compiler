package cool.ast;

import cool.semantic.Scope;
import cool.semantic.symbols.ClassSymbol;
import cool.semantic.symbols.Symbol;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.Token;
import java.util.LinkedList;

public abstract class ASTNode {
    public Token token;
    public ParserRuleContext ctx;

    ASTNode(Token token, ParserRuleContext ctx) {
        this.token = token;
        this.ctx = ctx;
    }

    public abstract <T> T accept(ASTVisitor<T> visitor);

    public abstract static class Expression extends ASTNode {
        Expression(Token token, ParserRuleContext ctx) {
            super(token, ctx);
        }
    }

    public static class IntLiteral extends Expression {
        IntLiteral(Token token, ParserRuleContext ctx) {
            super(token, ctx);
        }

        public <T> T accept(ASTVisitor<T> visitor) {
            return visitor.visit(this);
        }
    }

    public static class BoolLiteral extends Expression {
        BoolLiteral(Token token, ParserRuleContext ctx) {
            super(token, ctx);
        }

        public <T> T accept(ASTVisitor<T> visitor) {
            return visitor.visit(this);
        }
    }

    public static class StringLiteral extends Expression {
        StringLiteral(Token token, ParserRuleContext ctx) {
            super(token, ctx);
        }

        public <T> T accept(ASTVisitor<T> visitor) {
            return visitor.visit(this);
        }
    }

    public static class UnaryMinus extends Expression {
        public Expression expr;

        UnaryMinus(Token op, ParserRuleContext ctx, Expression expr) {
            super(op, ctx);
            this.expr = expr;
        }

        public <T> T accept(ASTVisitor<T> visitor) {
            return visitor.visit(this);
        }
    }

    public static class Not extends Expression {
        public Expression expr;

        Not(Token op, ParserRuleContext ctx, Expression expr) {
            super(op, ctx);
            this.expr = expr;
        }

        public <T> T accept(ASTVisitor<T> visitor) {
            return visitor.visit(this);
        }
    }

    public static class IsVoid extends Expression {
        public Expression expr;

        IsVoid(Token op, ParserRuleContext ctx, Expression expr) {
            super(op, ctx);
            this.expr = expr;
        }

        public <T> T accept(ASTVisitor<T> visitor) {
            return visitor.visit(this);
        }
    }

    public static class Arithmetic extends Expression {
        public Expression left;
        public Expression right;

        Arithmetic(Token op, ParserRuleContext ctx, Expression left, Expression right) {
            super(op, ctx);
            this.left = left;
            this.right = right;
        }

        public <T> T accept(ASTVisitor<T> visitor) {
            return visitor.visit(this);
        }
    }

    public static class Relational extends Expression {
        public Expression left;
        public Expression right;

        Relational(Token op, ParserRuleContext ctx, Expression left, Expression right) {
            super(op, ctx);
            this.left = left;
            this.right = right;
        }

        public <T> T accept(ASTVisitor<T> visitor) {
            return visitor.visit(this);
        }
    }

    public static class Id extends Expression {
        public Symbol symbol;
        public Scope scope;

        Id(Token token, ParserRuleContext ctx) {
            super(token, ctx);
        }

        public <T> T accept(ASTVisitor<T> visitor) {
            return visitor.visit(this);
        }

        public void setSymbol(Symbol symbol) {
            this.symbol = symbol;
        }

        public void setScope(Scope scope) {
            this.scope = scope;
        }
    }

    public static class Type extends ASTNode {
        public ClassSymbol classType;

        Type(Token token, ParserRuleContext ctx) {
            super(token, ctx);
        }

        public <T> T accept(ASTVisitor<T> visitor) {
            return visitor.visit(this);
        }
    }

    public static class New extends Expression {
        public Type type;

        New(Token token, ParserRuleContext ctx, Type type) {
            super(token, ctx);
            this.type = type;
        }

        public <T> T accept(ASTVisitor<T> visitor) {
            return visitor.visit(this);
        }
    }

    public static class Assign extends Expression {
        public Id id;
        public Expression expr;

        Assign(Token token, ParserRuleContext ctx, Id id, Expression expr) {
            super(token, ctx);
            this.id = id;
            this.expr = expr;
        }

        public <T> T accept(ASTVisitor<T> visitor) {
            return visitor.visit(this);
        }
    }

    public static class If extends Expression {
        public Expression cond;
        public Expression thenBranch;
        public Expression elseBranch;

        If(Token token, ParserRuleContext ctx, Expression cond, Expression thenBranch, Expression elseBranch) {
            super(token, ctx);
            this.cond = cond;
            this.thenBranch = thenBranch;
            this.elseBranch = elseBranch;
        }

        public <T> T accept(ASTVisitor<T> visitor) {
            return visitor.visit(this);
        }
    }

    public static class While extends Expression {
        public Expression cond;
        public Expression body;

        While(Token token, ParserRuleContext ctx, Expression cond, Expression body) {
            super(token, ctx);
            this.cond = cond;
            this.body = body;
        }

        public <T> T accept(ASTVisitor<T> visitor) {
            return visitor.visit(this);
        }
    }

    public static class BranchCase extends Expression {
        public Id id;
        public Type type;
        public Expression body;

        BranchCase(Token token, ParserRuleContext ctx, Id id, Type type, Expression body) {
            super(token, ctx);
            this.id = id;
            this.type = type;
            this.body = body;
        }

        public <T> T accept(ASTVisitor<T> visitor) {
            return visitor.visit(this);
        }
    }

    public static class Case extends Expression {
        public Expression expr;
        public LinkedList<BranchCase> branchCases;

        Case(Token token, ParserRuleContext ctx, Expression expr, LinkedList<BranchCase> branchCases) {
            super(token, ctx);
            this.expr = expr;
            this.branchCases = branchCases;
        }

        public <T> T accept(ASTVisitor<T> visitor) {
            return visitor.visit(this);
        }
    }

    public static class ExplicitCall extends Expression {
        public Expression caller;
        public Type atType;
        public Id methodId;
        public LinkedList<Expression> args;

        ExplicitCall(Token token, ParserRuleContext ctx, Expression caller, Type atType, Id methodId, LinkedList<Expression> args) {
            super(token, ctx);
            this.caller = caller;
            this.atType = atType;
            this.methodId = methodId;
            this.args = args;
        }

        public <T> T accept(ASTVisitor<T> visitor) {
            return visitor.visit(this);
        }
    }

    public static class ImplicitCall extends Expression {
        public Id methodId;
        public LinkedList<Expression> args;

        ImplicitCall(Token token, ParserRuleContext ctx, Id methodId, LinkedList<Expression> args) {
            super(token, ctx);
            this.methodId = methodId;
            this.args = args;
        }

        public <T> T accept(ASTVisitor<T> visitor) {
            return visitor.visit(this);
        }
    }

    public abstract static class Definition extends ASTNode {
        Definition(Token token, ParserRuleContext ctx) {
            super(token, ctx);
        }
    }

    public static class LocalLetDef extends Definition {
        public Type type;
        public Id id;
        public Expression initExpr;

        LocalLetDef(Token token, ParserRuleContext ctx, Type type, Id id, Expression initExpr) {
            super(token, ctx);
            this.type = type;
            this.id = id;
            this.initExpr = initExpr;
        }

        public <T> T accept(ASTVisitor<T> visitor) {
            return visitor.visit(this);
        }
    }

    public static class Let extends Expression {
        public LinkedList<LocalLetDef> locals;
        public Expression body;

        Let(Token token, ParserRuleContext ctx, LinkedList<LocalLetDef> locals, Expression body) {
            super(token, ctx);
            this.locals = locals;
            this.body = body;
        }

        public <T> T accept(ASTVisitor<T> visitor) {
            return visitor.visit(this);
        }
    }

    public abstract static class Feature extends Definition {
        Feature(Token token, ParserRuleContext ctx) {
            super(token, ctx);
        }
    }

    public static class AttributeDef extends Feature {
        public Type type;
        public Id id;
        public Expression initExpr;

        AttributeDef(Token token, ParserRuleContext ctx, Type type, Id id, Expression initExpr) {
            super(token, ctx);
            this.type = type;
            this.id = id;
            this.initExpr = initExpr;
        }

        public <T> T accept(ASTVisitor<T> visitor) {
            return visitor.visit(this);
        }
    }

    public static class FormalDef extends Definition {
        public Type type;
        public Id id;

        FormalDef(Token token, ParserRuleContext ctx, Type type, Id id) {
            super(token, ctx);
            this.type = type;
            this.id = id;
        }

        public <T> T accept(ASTVisitor<T> visitor) {
            return visitor.visit(this);
        }
    }

    public static class MethodDef extends Feature {
        public Type retType;
        public Id methodId;
        public LinkedList<FormalDef> formals;
        public Expression body;
        public String internalName;

        MethodDef(Token token, ParserRuleContext ctx, Type retType, Id methodId, LinkedList<FormalDef> formals, Expression body) {
            super(token, ctx);
            this.retType = retType;
            this.methodId = methodId;
            this.formals = formals;
            this.body = body;
            this.internalName = "_" + methodId.token.getText();
        }

        public <T> T accept(ASTVisitor<T> visitor) {
            return visitor.visit(this);
        }
    }

    public static class ClassDef extends Definition {
        public Id classId;
        public Type parentType;
        public LinkedList<Feature> features;

        ClassDef(Token token, ParserRuleContext ctx, Id classId, Type parentType, LinkedList<Feature> features) {
            super(token, ctx);
            this.classId = classId;
            this.parentType = parentType;
            this.features = features;
        }

        public <T> T accept(ASTVisitor<T> visitor) {
            return visitor.visit(this);
        }
    }

    public static class Block extends Expression {
        public LinkedList<Expression> exprs;

        Block(Token token, ParserRuleContext ctx, LinkedList<Expression> exprs) {
            super(token, ctx);
            this.exprs = exprs;
        }

        public <T> T accept(ASTVisitor<T> visitor) {
            return visitor.visit(this);
        }
    }

    public static class Program extends ASTNode {
        public LinkedList<ClassDef> classes;

        Program(Token token, ParserRuleContext ctx, LinkedList<ClassDef> classes) {
            super(token, ctx);
            this.classes = classes;
        }

        public <T> T accept(ASTVisitor<T> visitor) {
            return visitor.visit(this);
        }
    }
}
