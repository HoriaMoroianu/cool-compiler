package cool.ast;

import cool.parser.CoolParser;
import cool.parser.CoolParserBaseVisitor;

import java.util.LinkedList;

public class ASTConstructor extends CoolParserBaseVisitor<ASTNode> {
    @Override
    public ASTNode visitProgram(CoolParser.ProgramContext ctx) {
        LinkedList<ASTNode.ClassDef> classes = new LinkedList<>();
        for (var child : ctx.classes) {
            classes.add((ASTNode.ClassDef)visit(child));
        }
        return new ASTNode.Program(ctx.start, ctx, classes);
    }

    @Override
    public ASTNode visitClass(CoolParser.ClassContext ctx) {
        LinkedList<ASTNode.Feature> features = new LinkedList<>();
        for (var feature : ctx.features) {
            features.add((ASTNode.Feature)visit(feature));
        }

        return new ASTNode.ClassDef(
                ctx.start,
                ctx,
                new ASTNode.Id(ctx.type, ctx),
                ctx.parent != null ? new ASTNode.Type(ctx.parent, ctx) : null,
                features);
    }

    @Override
    public ASTNode visitMethodDef(CoolParser.MethodDefContext ctx) {
        LinkedList<ASTNode.FormalDef> formals = new LinkedList<>();
        for (var formal : ctx.formals) {
            formals.add((ASTNode.FormalDef)visit(formal));
        }

        return new ASTNode.MethodDef(
                ctx.start,
                ctx,
                new ASTNode.Type(ctx.type, ctx),
                new ASTNode.Id(ctx.name, ctx),
                formals,
                (ASTNode.Expression)visit(ctx.body));
    }

    @Override
    public ASTNode visitAttrDef(CoolParser.AttrDefContext ctx) {
        return new ASTNode.AttributeDef(
                ctx.start,
                ctx,
                new ASTNode.Type(ctx.type, ctx),
                new ASTNode.Id(ctx.name, ctx),
                ctx.init != null ? (ASTNode.Expression) visit(ctx.init) : null);
    }

    @Override
    public ASTNode visitFormal(CoolParser.FormalContext ctx) {
        return new ASTNode.FormalDef(
                ctx.start,
                ctx,
                new ASTNode.Type(ctx.type, ctx),
                new ASTNode.Id(ctx.name, ctx));
    }

    @Override
    public ASTNode visitLocal(CoolParser.LocalContext ctx) {
        return new ASTNode.LocalLetDef(
                ctx.start,
                ctx,
                new ASTNode.Type(ctx.type, ctx),
                new ASTNode.Id(ctx.name, ctx),
                ctx.init != null ? (ASTNode.Expression) visit(ctx.init) : null);
    }

    @Override
    public ASTNode visitBranch(CoolParser.BranchContext ctx) {
        return new ASTNode.BranchCase(
                ctx.start,
                ctx,
                new ASTNode.Id(ctx.name, ctx),
                new ASTNode.Type(ctx.type, ctx),
                (ASTNode.Expression) visit(ctx.body));
    }

    @Override
    public ASTNode visitNewType(CoolParser.NewTypeContext ctx) {
        return new ASTNode.New(ctx.start, ctx, new ASTNode.Type(ctx.type, ctx));
    }

    @Override
    public ASTNode visitString(CoolParser.StringContext ctx) {
        return new ASTNode.StringLiteral(ctx.STRING().getSymbol(), ctx);
    }

    @Override
    public ASTNode visitBool(CoolParser.BoolContext ctx) {
        return new ASTNode.BoolLiteral(ctx.BOOL().getSymbol(), ctx);
    }

    @Override
    public ASTNode visitIsvoid(CoolParser.IsvoidContext ctx) {
        return new ASTNode.IsVoid(ctx.start, ctx, (ASTNode.Expression) visit(ctx.e));
    }

    @Override
    public ASTNode visitArithmetic(CoolParser.ArithmeticContext ctx) {
        return new ASTNode.Arithmetic(
                ctx.op,
                ctx,
                (ASTNode.Expression) visit(ctx.left),
                (ASTNode.Expression) visit(ctx.right));
    }

    @Override
    public ASTNode visitWhile(CoolParser.WhileContext ctx) {
        return new ASTNode.While(
                ctx.start,
                ctx,
                (ASTNode.Expression) visit(ctx.cond),
                (ASTNode.Expression) visit(ctx.body));
    }

    @Override
    public ASTNode visitExplicitCall(CoolParser.ExplicitCallContext ctx) {
        LinkedList<ASTNode.Expression> args = new LinkedList<>();
        for (var arg : ctx.args) {
            args.add((ASTNode.Expression)visit(arg));
        }

        return new ASTNode.ExplicitCall(
                ctx.start,
                ctx,
                (ASTNode.Expression) visit(ctx.caller),
                ctx.type != null ? new ASTNode.Type(ctx.type, ctx) : null,
                new ASTNode.Id(ctx.methodName, ctx),
                args);
    }

    @Override
    public ASTNode visitInt(CoolParser.IntContext ctx) {
        return new ASTNode.IntLiteral(ctx.INT().getSymbol(), ctx);
    }

    @Override
    public ASTNode visitImplicitCall(CoolParser.ImplicitCallContext ctx) {
        LinkedList<ASTNode.Expression> args = new LinkedList<>();
        for (var arg : ctx.args) {
            args.add((ASTNode.Expression)visit(arg));
        }

        return new ASTNode.ImplicitCall(
                ctx.start,
                ctx,
                new ASTNode.Id(ctx.methodName, ctx),
                args);
    }

    @Override
    public ASTNode visitParen(CoolParser.ParenContext ctx) {
        return visit(ctx.e);
    }

    @Override
    public ASTNode visitNotExpr(CoolParser.NotExprContext ctx) {
        return new ASTNode.Not(
                ctx.NOT().getSymbol(),
                ctx,
                (ASTNode.Expression) visit(ctx.e));
    }

    @Override
    public ASTNode visitUnaryMinus(CoolParser.UnaryMinusContext ctx) {
        return new ASTNode.UnaryMinus(
                ctx.TILDE().getSymbol(),
                ctx,
                (ASTNode.Expression) visit(ctx.e));
    }

    @Override
    public ASTNode visitLet(CoolParser.LetContext ctx) {
        LinkedList<ASTNode.LocalLetDef> args = new LinkedList<>();
        for (var local : ctx.defs) {
            args.add((ASTNode.LocalLetDef) visit(local));
        }

        return new ASTNode.Let(
                ctx.start,
                ctx,
                args,
                (ASTNode.Expression) visit(ctx.body));
    }

    @Override
    public ASTNode visitRelational(CoolParser.RelationalContext ctx) {
        return new ASTNode.Relational(
                ctx.op,
                ctx,
                (ASTNode.Expression) visit(ctx.left),
                (ASTNode.Expression) visit(ctx.right));
    }

    @Override
    public ASTNode visitId(CoolParser.IdContext ctx) {
        return new ASTNode.Id(ctx.ID().getSymbol(), ctx);
    }

    @Override
    public ASTNode visitBlockExpr(CoolParser.BlockExprContext ctx) {
        LinkedList<ASTNode.Expression> args = new LinkedList<>();
        for (var expr : ctx.exprs) {
            args.add((ASTNode.Expression) visit(expr));
        }

        return new ASTNode.Block(ctx.start, ctx, args);
    }

    @Override
    public ASTNode visitIf(CoolParser.IfContext ctx) {
        return new ASTNode.If(
                ctx.start,
                ctx,
                (ASTNode.Expression) visit(ctx.cond),
                (ASTNode.Expression) visit(ctx.thenBranch),
                (ASTNode.Expression) visit(ctx.elseBranch));
    }

    @Override
    public ASTNode visitCase(CoolParser.CaseContext ctx) {
        LinkedList<ASTNode.BranchCase> branches = new LinkedList<>();
        for (var branch : ctx.branches) {
            branches.add((ASTNode.BranchCase) visit(branch));
        }

        return new ASTNode.Case(
                ctx.start,
                ctx,
                (ASTNode.Expression) visit(ctx.cond),
                branches);
    }

    @Override
    public ASTNode visitAssign(CoolParser.AssignContext ctx) {
        return new ASTNode.Assign(
                ctx.ASSIGN().getSymbol(),
                ctx,
                new ASTNode.Id(ctx.name, ctx),
                (ASTNode.Expression) visit(ctx.value));
    }
}
