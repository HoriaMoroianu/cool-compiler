package cool.semantic;

import cool.ast.ASTNode;
import cool.ast.ASTVisitor;
import cool.semantic.symbols.ClassSymbol;
import cool.semantic.symbols.IdSymbol;
import cool.semantic.symbols.MethodSymbol;

public class DefinitionPassVisitor implements ASTVisitor<Void> {
    private Scope currentScope = SymbolTable.OBJECT;

    @Override
    public Void visit(ASTNode.IntLiteral intLiteral) {
        return null;
    }

    @Override
    public Void visit(ASTNode.BoolLiteral boolLiteral) {
        return null;
    }

    @Override
    public Void visit(ASTNode.StringLiteral stringLiteral) {
        return null;
    }

    @Override
    public Void visit(ASTNode.UnaryMinus unaryMinus) {
        unaryMinus.expr.accept(this);
        return null;
    }

    @Override
    public Void visit(ASTNode.Not not) {
        not.expr.accept(this);
        return null;
    }

    @Override
    public Void visit(ASTNode.IsVoid isVoid) {
        isVoid.expr.accept(this);
        return null;
    }

    @Override
    public Void visit(ASTNode.Arithmetic arithmetic) {
        arithmetic.left.accept(this);
        arithmetic.right.accept(this);
        return null;
    }

    @Override
    public Void visit(ASTNode.Relational relational) {
        relational.left.accept(this);
        relational.right.accept(this);
        return null;
    }

    @Override
    public Void visit(ASTNode.Id id) {
        id.scope = currentScope;
        return null;
    }

    @Override
    public Void visit(ASTNode.Type type) {
        return null;
    }

    @Override
    public Void visit(ASTNode.New neww) {
        var newType = SymbolTable.PROGRAM_TYPES.get(neww.type.token.getText());
        if (newType == null) {
            SymbolTable.error(neww.type.ctx, neww.type.token,
                    "new is used with undefined type " + neww.type.token.getText());
            neww.type.classType = null;
            return null;
        }
        neww.type.classType = newType != SymbolTable.SELF_TYPE ? newType
                : new ClassSymbol("SELF_TYPE", currentScope.getClosestClass());
        return null;
    }

    @Override
    public Void visit(ASTNode.Assign assign) {
        assign.id.accept(this);
        assign.expr.accept(this);
        return null;
    }

    @Override
    public Void visit(ASTNode.If iff) {
        iff.cond.accept(this);
        iff.thenBranch.accept(this);
        iff.elseBranch.accept(this);
        return null;
    }

    @Override
    public Void visit(ASTNode.While whilee) {
        whilee.cond.accept(this);
        whilee.body.accept(this);
        return null;
    }

    @Override
    public Void visit(ASTNode.BranchCase branchCase) {
        var branchId = branchCase.id;
        var branchName = branchId.token.getText();

        if (branchName.equals("self")) {
            SymbolTable.error(branchId.ctx, branchId.token, "Case variable has illegal name self");
            return null;
        }

        var branchSymbol = new IdSymbol(branchName);
        currentScope.add(branchSymbol);
        branchId.setScope(currentScope);
        branchId.setSymbol(branchSymbol);

        var typeName = branchCase.type.token.getText();
        if (typeName.equals("SELF_TYPE")) {
            SymbolTable.error(branchCase.type.ctx, branchCase.type.token,
                    "Case variable " + branchName + " has illegal type SELF_TYPE");
            return null;
        }

        var branchType = SymbolTable.PROGRAM_TYPES.get(typeName);
        if (branchType == null) {
            SymbolTable.error(branchCase.type.ctx, branchCase.type.token,
                    "Case variable " + branchName + " has undefined type " + typeName);
            return null;
        }
        branchSymbol.setType(branchType);
        branchCase.body.accept(this);
        return null;
    }

    @Override
    public Void visit(ASTNode.Case casee) {
        casee.expr.accept(this);
        for (var branch : casee.branchCases) {
            currentScope = new DefaultScope(currentScope);
            branch.accept(this);
            currentScope = currentScope.getParent();
        }
        return null;
    }

    @Override
    public Void visit(ASTNode.ExplicitCall explicitCall) {
        explicitCall.caller.accept(this);
        explicitCall.methodId.accept(this);
        explicitCall.args.forEach(arg -> arg.accept(this));

        if (explicitCall.atType == null) {
            return null;
        }

        var atType = SymbolTable.PROGRAM_TYPES.get(explicitCall.atType.token.getText());
        if (atType == null) {
            return null;
        }

        if (atType == SymbolTable.SELF_TYPE) {
            return null;
        }

        explicitCall.atType.classType = atType;
        return null;
    }

    @Override
    public Void visit(ASTNode.ImplicitCall implicitCall) {
        implicitCall.methodId.accept(this);
        implicitCall.args.forEach(arg -> arg.accept(this));
        return null;
    }

    @Override
    public Void visit(ASTNode.LocalLetDef localLetDef) {
        // Variables must not be visible in their own initialization expressions
        if (localLetDef.initExpr != null) {
            localLetDef.initExpr.accept(this);
        }
        currentScope = new DefaultScope(currentScope);

        var localId = localLetDef.id;
        var localName = localId.token.getText();

        if (localName.equals("self")) {
            SymbolTable.error(localId.ctx, localId.token, "Let variable has illegal name self");
            return null;
        }

        var localSymbol = new IdSymbol(localName);
        currentScope.add(localSymbol);
        localId.setScope(currentScope);
        localId.setSymbol(localSymbol);

        var localType = SymbolTable.PROGRAM_TYPES.get(localLetDef.type.token.getText());
        if (localType == null) {
            SymbolTable.error(localLetDef.type.ctx, localLetDef.type.token,
                    "Let variable " + localName + " has undefined type " + localLetDef.type.token.getText());
            return null;
        }

        localSymbol.setType(localType != SymbolTable.SELF_TYPE ? localType
                : new ClassSymbol("SELF_TYPE", currentScope.getClosestClass()));

        return null;
    }

    @Override
    public Void visit(ASTNode.Let let) {
        var startingScope = currentScope;

        for (var localDef : let.locals) {
            localDef.accept(this);
        }
        let.body.accept(this);
        currentScope = startingScope;
        return null;
    }

    @Override
    public Void visit(ASTNode.AttributeDef attributeDef) {
        var attrId = attributeDef.id;
        var attrName = attrId.token.getText();

        // Check for illegal attribute name self
        if (attrName.equals("self")) {
            SymbolTable.error(attrId.ctx, attrId.token, "Class " + currentScope + " has attribute with illegal name self");
            return null;
        }

        // Create a new IdSymbol for the attribute
        var atrSymbol = new IdSymbol(attrName);

        // Try to add the attribute to the current scope
        if (!currentScope.add(atrSymbol)) {
            SymbolTable.error(attrId.ctx, attrId.token, "Class " + currentScope + " redefines attribute " + attrName);
            return null;
        }

        // Attach scope and symbol to the attribute id node
        attrId.setScope(currentScope);
        attrId.setSymbol(atrSymbol);

        // Check for undefined type
        var attrType = SymbolTable.PROGRAM_TYPES.get(attributeDef.type.token.getText());
        if (attrType == null) {
            SymbolTable.error(attributeDef.type.ctx, attributeDef.type.token,
                    "Class " + currentScope + " has attribute " + attrName +
                            " with undefined type " + attributeDef.type.token.getText());
            return null;
        }

        // Set the type of the attribute symbol
        atrSymbol.setType(attrType != SymbolTable.SELF_TYPE ? attrType
                : new ClassSymbol("SELF_TYPE", (ClassSymbol) currentScope));

        // Visit the initialization expression if it exists
        if (attributeDef.initExpr != null) {
            attributeDef.initExpr.accept(this);
        }
        return null;
    }

    @Override
    public Void visit(ASTNode.FormalDef formalDef) {
        var formalId = formalDef.id;
        var formalName = formalId.token.getText();

        if (formalName.equals("self")) {
            SymbolTable.error(formalId.ctx, formalId.token,
                    "Method " + currentScope + " of class " + currentScope.getParent() +
                            " has formal parameter with illegal name self");
            return null;
        }

        var formalSymbol = new IdSymbol(formalName);

        if (!currentScope.add(formalSymbol)) {
            SymbolTable.error(formalId.ctx, formalId.token,
                    "Method " + currentScope + " of class " + currentScope.getParent() +
                            " redefines formal parameter " + formalName);
            return null;
        }

        formalId.setScope(currentScope);
        formalId.setSymbol(formalSymbol);

        var typeName = formalDef.type.token.getText();
        if (typeName.equals("SELF_TYPE")) {
            SymbolTable.error(formalDef.type.ctx, formalDef.type.token,
                    "Method " + currentScope + " of class " + currentScope.getParent() +
                            " has formal parameter " + formalName + " with illegal type SELF_TYPE");
            return null;
        }

        // Check for undefined type
        var formalType = SymbolTable.PROGRAM_TYPES.get(typeName);
        if (formalType == null) {
            SymbolTable.error(formalDef.type.ctx, formalDef.type.token,
                    "Method " + currentScope + " of class " + currentScope.getParent() +
                            " has formal parameter " + formalName + " with undefined type " + typeName);
            return null;
        }

        // Set the type of the attribute symbol
        formalSymbol.setType(formalType);
        return null;
    }

    @Override
    public Void visit(ASTNode.MethodDef methodDef) {
        var methodId = methodDef.methodId;
        var methodSymbol = new MethodSymbol(methodDef.internalName, currentScope);

        if (!currentScope.add(methodSymbol)) {
            SymbolTable.error(methodId.ctx, methodId.token, "Class " + currentScope + " redefines method " + methodSymbol);
            return null;
        }

        // Attach scope and symbol to the method id node
        methodId.setScope(currentScope);
        methodId.setSymbol(methodSymbol);

        // Check for undefined return type
        var methodType = SymbolTable.PROGRAM_TYPES.get(methodDef.retType.token.getText());
        if (methodType == null) {
            SymbolTable.error(methodDef.retType.ctx, methodDef.retType.token,
                    "Class " + currentScope + " has method " + methodSymbol +
                            " with undefined return type " + methodDef.retType.token.getText());
            return null;
        }
        methodSymbol.setType(methodType);

        // Visit formals and method body
        currentScope = methodSymbol;
        methodDef.formals.forEach(f -> f.accept(this));
        methodDef.body.accept(this);
        currentScope = currentScope.getParent();
        return null;
    }

    @Override
    public Void visit(ASTNode.ClassDef classDef) {
        currentScope = classDef.classId.scope;
        currentScope.add(new IdSymbol("self", new ClassSymbol("SELF_TYPE", (ClassSymbol) currentScope)));
        classDef.features.forEach(feature -> feature.accept(this));
        currentScope = SymbolTable.OBJECT;
        return null;
    }

    @Override
    public Void visit(ASTNode.Block block) {
        currentScope = new DefaultScope(currentScope);
        block.exprs.forEach(expr -> expr.accept(this));
        currentScope = currentScope.getParent();
        return null;
    }

    @Override
    public Void visit(ASTNode.Program program) {
        program.classes.forEach(classDef -> classDef.accept(this));
        return null;
    }
}
