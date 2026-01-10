package cool.ast;

public class ASTPrinter implements ASTVisitor<Void> {
    private int indent = 0;

    private void printIndent(String str) {
        for (int i = 0; i < indent; i++)
            System.out.print("  ");
        System.out.println(str);
    }

    @Override
    public Void visit(ASTNode.IntLiteral intLiteral) {
        printIndent(intLiteral.token.getText());
        return null;
    }

    @Override
    public Void visit(ASTNode.BoolLiteral boolLiteral) {
        printIndent(boolLiteral.token.getText());
        return null;
    }

    @Override
    public Void visit(ASTNode.StringLiteral stringLiteral) {
        printIndent(stringLiteral.token.getText());
        return null;
    }

    @Override
    public Void visit(ASTNode.UnaryMinus unaryMinus) {
        printIndent(unaryMinus.token.getText());
        indent++;
        unaryMinus.expr.accept(this);
        indent--;
        return null;
    }

    @Override
    public Void visit(ASTNode.Not not) {
        printIndent(not.token.getText());
        indent++;
        not.expr.accept(this);
        indent--;
        return null;
    }

    @Override
    public Void visit(ASTNode.IsVoid isVoid) {
        printIndent(isVoid.token.getText());
        indent++;
        isVoid.expr.accept(this);
        indent--;
        return null;
    }

    @Override
    public Void visit(ASTNode.Arithmetic arithmetic) {
        printIndent(arithmetic.token.getText());
        indent++;
        arithmetic.left.accept(this);
        arithmetic.right.accept(this);
        indent--;
        return null;
    }

    @Override
    public Void visit(ASTNode.Relational relational) {
        printIndent(relational.token.getText());
        indent++;
        relational.left.accept(this);
        relational.right.accept(this);
        indent--;
        return null;
    }

    @Override
    public Void visit(ASTNode.Id id) {
        printIndent(id.token.getText());
        return null;
    }

    @Override
    public Void visit(ASTNode.Type type) {
        return null;
    }

    @Override
    public Void visit(ASTNode.New neww) {
        printIndent("new");
        indent++;
        printIndent(neww.type.token.getText());
        indent--;
        return null;
    }

    @Override
    public Void visit(ASTNode.Assign assign) {
        printIndent(assign.token.getText());
        indent++;
        assign.id.accept(this);
        assign.expr.accept(this);
        indent--;
        return null;
    }

    @Override
    public Void visit(ASTNode.If iff) {
        printIndent("if");
        indent++;
        iff.cond.accept(this);
        iff.thenBranch.accept(this);
        iff.elseBranch.accept(this);
        indent--;
        return null;
    }

    @Override
    public Void visit(ASTNode.While whilee) {
        printIndent("while");
        indent++;
        whilee.cond.accept(this);
        whilee.body.accept(this);
        indent--;
        return null;
    }

    @Override
    public Void visit(ASTNode.BranchCase branchCase) {
        printIndent("case branch");
        indent++;
        printIndent(branchCase.id.token.getText());
        printIndent(branchCase.type.token.getText());
        branchCase.body.accept(this);
        indent--;
        return null;
    }

    @Override
    public Void visit(ASTNode.Case casee) {
        printIndent("case");
        indent++;
        casee.expr.accept(this);
        casee.branchCases.forEach(branch -> branch.accept(this));
        indent--;
        return null;
    }

    @Override
    public Void visit(ASTNode.ExplicitCall explicitCall) {
        printIndent(".");
        indent++;
        explicitCall.caller.accept(this);
        if (explicitCall.atType != null) {
            printIndent(explicitCall.atType.token.getText());
        }
        printIndent(explicitCall.methodId.token.getText());
        explicitCall.args.forEach(arg -> arg.accept(this));
        indent--;
        return null;
    }

    @Override
    public Void visit(ASTNode.ImplicitCall implicitCall) {
        printIndent("implicit dispatch");
        indent++;
        printIndent(implicitCall.methodId.token.getText());
        implicitCall.args.forEach(arg -> arg.accept(this));
        indent--;
        return null;
    }

    @Override
    public Void visit(ASTNode.LocalLetDef localLetDef) {
        printIndent("local");
        indent++;
        printIndent(localLetDef.id.token.getText());
        printIndent(localLetDef.type.token.getText());
        if (localLetDef.initExpr != null) {
            localLetDef.initExpr.accept(this);
        }
        indent--;
        return null;
    }

    @Override
    public Void visit(ASTNode.Let let) {
        printIndent("let");
        indent++;
        let.locals.forEach(localDef -> localDef.accept(this));
        let.body.accept(this);
        indent--;
        return null;
    }

    @Override
    public Void visit(ASTNode.AttributeDef attributeDef) {
        printIndent("attribute");
        indent++;
        printIndent(attributeDef.id.token.getText());
        printIndent(attributeDef.type.token.getText());
        if (attributeDef.initExpr != null) {
            attributeDef.initExpr.accept(this);
        }
        indent--;
        return null;
    }

    @Override
    public Void visit(ASTNode.FormalDef formalDef) {
        printIndent("formal");
        indent++;
        printIndent(formalDef.id.token.getText());
        printIndent(formalDef.type.token.getText());
        indent--;
        return null;
    }

    @Override
    public Void visit(ASTNode.MethodDef methodDef) {
        printIndent("method");
        indent++;
        printIndent(methodDef.methodId.token.getText());
        methodDef.formals.forEach(formalDef -> formalDef.accept(this));
        printIndent(methodDef.retType.token.getText());
        methodDef.body.accept(this);
        indent--;
        return null;
    }

    @Override
    public Void visit(ASTNode.ClassDef classDef) {
        printIndent("class");
        indent++;
        printIndent(classDef.classId.token.getText());
        if (classDef.parentType != null) {
            printIndent(classDef.parentType.token.getText());
        }

        classDef.features.forEach(feature -> feature.accept(this));
        indent--;
        return null;
    }

    @Override
    public Void visit(ASTNode.Block block) {
        printIndent("block");
        indent++;
        block.exprs.forEach(expr -> expr.accept(this));
        indent--;
        return null;
    }

    @Override
    public Void visit(ASTNode.Program program) {
        printIndent("program");
        indent++;
        program.classes.forEach(classDef -> classDef.accept(this));
        indent--;
        return null;
    }
}
