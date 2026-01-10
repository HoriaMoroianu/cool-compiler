package cool.semantic;

import cool.ast.ASTNode;
import cool.ast.ASTVisitor;
import cool.semantic.symbols.ClassSymbol;
import cool.semantic.symbols.IdSymbol;
import cool.semantic.symbols.MethodSymbol;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

public class ResolutionPassVisitor implements ASTVisitor<ClassSymbol> {
    @Override
    public ClassSymbol visit(ASTNode.IntLiteral intLiteral) {
        return SymbolTable.INT;
    }

    @Override
    public ClassSymbol visit(ASTNode.BoolLiteral boolLiteral) {
        return SymbolTable.BOOL;
    }

    @Override
    public ClassSymbol visit(ASTNode.StringLiteral stringLiteral) {
        return SymbolTable.STRING;
    }

    private void isInteger(ClassSymbol type, ASTNode.Expression expr, String op) {
        if (type != null && !type.equals(SymbolTable.INT)) {
            SymbolTable.error(expr.ctx, expr.token, "Operand of " + op + " has type " + type + " instead of Int");
        }
    }

    @Override
    public ClassSymbol visit(ASTNode.UnaryMinus unaryMinus) {
        var minusType = unaryMinus.expr.accept(this);
        isInteger(minusType, unaryMinus.expr, unaryMinus.token.getText());
        return SymbolTable.INT;
    }

    @Override
    public ClassSymbol visit(ASTNode.Not not) {
        var notType = not.expr.accept(this);
        if (notType != null && !notType.equals(SymbolTable.BOOL)) {
            SymbolTable.error(not.expr.ctx, not.expr.token, "Operand of not has type " + notType + " instead of Bool");
        }
        return SymbolTable.BOOL;
    }

    @Override
    public ClassSymbol visit(ASTNode.IsVoid isVoid) {
        isVoid.expr.accept(this);
        return SymbolTable.BOOL;
    }

    @Override
    public ClassSymbol visit(ASTNode.Arithmetic arithmetic) {
        var leftType = arithmetic.left.accept(this);
        var rightType = arithmetic.right.accept(this);
        isInteger(leftType, arithmetic.left, arithmetic.token.getText());
        isInteger(rightType, arithmetic.right, arithmetic.token.getText());
        return SymbolTable.INT;
    }

    private void areComparable(ClassSymbol type1, ClassSymbol type2, ASTNode.Relational rel) {
        if (type1 == null || type2 == null) {
            SymbolTable.error(rel.ctx, rel.token, "Cannot compare " + type1 + " with " + type2);
            return;
        }

        // Any types may be freely compared except Int, String and Bool,
        // which may only be compared with objects of the same type
        var exceptionTypes = new HashSet<>(Set.of(SymbolTable.INT, SymbolTable.BOOL, SymbolTable.STRING));
        if (!exceptionTypes.contains(type1) && !exceptionTypes.contains(type2)) {
            return;
        }
        if (type1.equals(type2)) {
            return;
        }
        SymbolTable.error(rel.ctx, rel.token, "Cannot compare " + type1 + " with " + type2);
    }

    @Override
    public ClassSymbol visit(ASTNode.Relational relational) {
        var leftType = relational.left.accept(this);
        var rightType = relational.right.accept(this);
        var op = relational.token.getText();

        if (op.equals("=")) {
            areComparable(leftType, rightType, relational);
            return SymbolTable.BOOL;
        }
        isInteger(leftType, relational.left, op);
        isInteger(rightType, relational.right, op);
        return SymbolTable.BOOL;
    }

    @Override
    public ClassSymbol visit(ASTNode.Id id) {
        var idSymbol = (IdSymbol) id.scope.lookup(id.token.getText());
        if (idSymbol == null) {
            SymbolTable.error(id.ctx, id.token, "Undefined identifier " + id.token.getText());
            return null;
        }
        return idSymbol.getType();
    }

    @Override
    public ClassSymbol visit(ASTNode.Type type) {
        return type.classType;
    }

    @Override
    public ClassSymbol visit(ASTNode.New neww) {
        return neww.type.classType;
    }

    @Override
    public ClassSymbol visit(ASTNode.Assign assign) {
        var exprType = assign.expr.accept(this);

        if (assign.id.token.getText().equals("self")) {
            SymbolTable.error(assign.id.ctx, assign.id.token, "Cannot assign to self");
            return null;
        }
        var idType = assign.id.accept(this);

        if (exprType != null && !exprType.isSubtypeOf(idType)) {
            SymbolTable.error(assign.expr.ctx, assign.expr.token,
                    "Type " + exprType + " of assigned expression is incompatible with declared type " + idType +
                            " of identifier " + assign.id.token.getText());
            return null;
        }
        return exprType;
    }

    @Override
    public ClassSymbol visit(ASTNode.If iff) {
        var condType = iff.cond.accept(this);
        var thenType = iff.thenBranch.accept(this);
        var elseType = iff.elseBranch.accept(this);

        if (condType != null && !condType.equals(SymbolTable.BOOL)) {
            SymbolTable.error(iff.cond.ctx, iff.cond.token,
                    "If condition has type " + condType + " instead of Bool");
        }
        return thenType.lowestUpperBound(elseType);
    }

    @Override
    public ClassSymbol visit(ASTNode.While whilee) {
        var condType = whilee.cond.accept(this);
        whilee.body.accept(this);

        if (condType != null && !condType.equals(SymbolTable.BOOL)) {
            SymbolTable.error(whilee.cond.ctx, whilee.cond.token,
                    "While condition has type " + condType + " instead of Bool");
        }
        return SymbolTable.OBJECT;
    }

    @Override
    public ClassSymbol visit(ASTNode.BranchCase branchCase) {
        return branchCase.body.accept(this);
    }

    @Override
    public ClassSymbol visit(ASTNode.Case casee) {
        casee.expr.accept(this);
        casee.expr.accept(this);

        return casee.branchCases.stream()
                .map(branch -> branch.accept(this))
                .filter(Objects::nonNull)
                .reduce(ClassSymbol::lowestUpperBound)
                .orElse(null);
    }

    @Override
    public ClassSymbol visit(ASTNode.ExplicitCall explicitCall) {
        var methodId = explicitCall.methodId;

        var callerType = explicitCall.caller.accept(this);
        if (callerType == null) {
            return null;
        }

        ClassSymbol parentClass;
        if (explicitCall.atType != null) {
            parentClass = SymbolTable.PROGRAM_TYPES.get(explicitCall.atType.token.getText());
            if (parentClass == null) {
                SymbolTable.error(explicitCall.atType.ctx, explicitCall.atType.token,
                        "Type " + explicitCall.atType.token.getText() +
                                " of static dispatch is undefined");
                return null;
            }

            if (parentClass == SymbolTable.SELF_TYPE) {
                SymbolTable.error(explicitCall.atType.ctx, explicitCall.atType.token,
                        "Type of static dispatch cannot be SELF_TYPE");
                return null;
            }

            if (!callerType.isSubtypeOf(parentClass)) {
                SymbolTable.error(explicitCall.atType.ctx, explicitCall.atType.token,
                        "Type " + parentClass + " of static dispatch is not a superclass of type " + callerType);
                return null;
            }
        } else {
            parentClass = callerType.isConcreteSelfType() ? callerType.getParent() : callerType;
        }

        var methodSymbol = (MethodSymbol) parentClass.lookup("_" + methodId.token.getText());

        if (methodSymbol == null) {
            SymbolTable.error(methodId.ctx, methodId.token,
                    "Undefined method " + methodId.token.getText() +
                            " in class " + parentClass);
            return null;
        }

        methodId.setSymbol(methodSymbol);
        var methodReturnType = methodSymbol.getType() == SymbolTable.SELF_TYPE ? callerType : methodSymbol.getType();

        if (explicitCall.args.size() != methodSymbol.getFormals().size()) {
            SymbolTable.error(explicitCall.methodId.ctx, explicitCall.methodId.token,
                    "Method " + methodSymbol + " of class " + parentClass +
                            " is applied to wrong number of arguments");
            return methodReturnType;
        }

        var formalIter = methodSymbol.getFormals().values().iterator();

        for (ASTNode.Expression expression : explicitCall.args) {
            var formal = (IdSymbol) formalIter.next();
            var formalType = formal.getType();
            var actualType = expression.accept(this);

            if (actualType != null && !actualType.isSubtypeOf(formalType)) {
                SymbolTable.error(expression.ctx, expression.token,
                        "In call to method " + methodSymbol + " of class " + parentClass +
                                ", actual type " + actualType + " of formal parameter " + formal +
                                " is incompatible with declared type " + formalType);
            }
        }
        return methodReturnType;
    }

    @Override
    public ClassSymbol visit(ASTNode.ImplicitCall implicitCall) {
        var methodId = implicitCall.methodId;
        var parentClass = methodId.scope.getClosestClass();

        var methodSymbol = (MethodSymbol) parentClass.lookup("_" + methodId.token.getText());

        if (methodSymbol == null) {
            SymbolTable.error(methodId.ctx, methodId.token,
                    "Undefined method " + methodId.token.getText() +
                            " in class " + parentClass);
            return null;
        }

        methodId.setSymbol(methodSymbol);
        var methodReturnType = methodSymbol.getType() != SymbolTable.SELF_TYPE ? methodSymbol.getType()
                : new ClassSymbol("SELF_TYPE", (ClassSymbol) methodSymbol.getParent());

        if (implicitCall.args.size() != methodSymbol.getFormals().size()) {
            SymbolTable.error(implicitCall.methodId.ctx, implicitCall.methodId.token,
                    "Method " + methodSymbol + " of class " + parentClass +
                            " is applied to wrong number of arguments");
            return methodReturnType;
        }

        var formalIter = methodSymbol.getFormals().values().iterator();

        for (ASTNode.Expression expression : implicitCall.args) {
            var formal = (IdSymbol) formalIter.next();
            var formalType = formal.getType();
            var actualType = expression.accept(this);

            if (actualType != null && !actualType.isSubtypeOf(formalType)) {
                SymbolTable.error(expression.ctx, expression.token,
                        "In call to method " + methodSymbol + " of class " + parentClass +
                                ", actual type " + actualType + " of formal parameter " + formal +
                                " is incompatible with declared type " + formalType);
            }
        }
        return methodReturnType;
    }

    @Override
    public ClassSymbol visit(ASTNode.LocalLetDef localLetDef) {
        if (localLetDef.initExpr == null) {
            return null;
        }

        var initType = localLetDef.initExpr.accept(this);
        if (initType == null) {
            return null;
        }

        var letSymbol = (IdSymbol) localLetDef.id.symbol;
        if (letSymbol == null) {
            return null;
        }

        var declaredType = letSymbol.getType();
        if (declaredType != null && !initType.isSubtypeOf(declaredType)) {
            SymbolTable.error(localLetDef.initExpr.ctx, localLetDef.initExpr.token,
                    "Type " + initType + " of initialization expression of identifier " + localLetDef.id.token.getText() +
                            " is incompatible with declared type " + declaredType);
        }
        return null;
    }

    @Override
    public ClassSymbol visit(ASTNode.Let let) {
        let.locals.forEach(local -> local.accept(this));
        return let.body.accept(this);
    }

    @Override
    public ClassSymbol visit(ASTNode.AttributeDef attributeDef) {
        var attrId = attributeDef.id;
        var attrName = attrId.token.getText();

        var classSymbol = (ClassSymbol) attributeDef.id.scope;
        if (classSymbol == null) {
            return null;
        }

        // Check for redefinition up the inheritance chain
        if (classSymbol.getParent() != null && classSymbol.getParent().lookup(attrName) != null) {
            SymbolTable.error(attrId.ctx, attrId.token, "Class " + classSymbol + " redefines inherited attribute " + attrName);
            return null;
        }

        // Check that the initialization expression type is compatible with the declared type
        var declaredType = ((IdSymbol) attrId.symbol).getType();
        if (attributeDef.initExpr == null) {
            return declaredType;
        }

        var initType = attributeDef.initExpr.accept(this);
        if (initType == null) {
            return null;
        }

        if (!initType.isSubtypeOf(declaredType)) {
            SymbolTable.error(attributeDef.initExpr.ctx, attributeDef.initExpr.token,
                    "Type " + initType + " of initialization expression of attribute " + attrName +
                            " is incompatible with declared type " + declaredType);
            return null;
        }
        return declaredType;
    }

    @Override
    public ClassSymbol visit(ASTNode.FormalDef formalDef) {
        return ((IdSymbol) formalDef.id.symbol).getType();
    }

    @Override
    public ClassSymbol visit(ASTNode.MethodDef methodDef) {
        var methodId = methodDef.methodId;
        var methodSymbol = (MethodSymbol) methodId.symbol;
        if (methodSymbol == null) {
            return null;
        }

        // Check for overriding errors up the inheritance chain
        if (!validateMethodOverride(methodDef, methodSymbol)) {
            return null;
        }

        // Check that the body type is compatible with the declared return type
        var bodyType = methodDef.body.accept(this);
        var returnType = !methodSymbol.getType().getName().equals("SELF_TYPE") ? methodSymbol.getType()
                : new ClassSymbol("SELF_TYPE", (ClassSymbol) methodSymbol.getParent());

        if (bodyType != null && !bodyType.isSubtypeOf(returnType)) {
            SymbolTable.error(methodDef.body.ctx, methodDef.body.token,
                    "Type " + bodyType + " of the body of method " + methodSymbol +
                            " is incompatible with declared return type " + returnType);
            return null;
        }
        return returnType;
    }

    private boolean validateMethodOverride(ASTNode.MethodDef methodDef, MethodSymbol methodSymbol) {
        // Check for overriding errors up the inheritance chain
        var grandParent = (ClassSymbol) methodSymbol.getParent().getParent();
        if (grandParent == null) {
            return true;
        }

        var initialMethod = (MethodSymbol) grandParent.lookup(methodDef.internalName);
        if (initialMethod == null) {
            return true;
        }

        // Check for same number of formal parameters
        if (methodSymbol.getFormals().size() != initialMethod.getFormals().size()) {
            SymbolTable.error(methodDef.methodId.ctx, methodDef.methodId.token,
                    "Class " + methodSymbol.getParent() + " overrides method " + methodSymbol +
                            " with different number of formal parameters");
            return false;
        }

        if (!methodSymbol.getType().equals(initialMethod.getType())) {
            SymbolTable.error(methodDef.retType.ctx, methodDef.retType.token,
                    "Class " + methodSymbol.getParent() + " overrides method " + methodSymbol +
                            " but changes return type from " + initialMethod.getType() +
                            " to " + methodSymbol.getType());
            return false;
        }

        boolean foundDifference = false;
        var actualIter = methodSymbol.getFormals().values().iterator();
        var initialIter = initialMethod.getFormals().values().iterator();

        for (var formal : methodDef.formals) {
            var formalName = formal.id.token.getText();
            var actualFormalType = ((IdSymbol) actualIter.next()).getType();
            var initialFormalType = ((IdSymbol) initialIter.next()).getType();

            if (!actualFormalType.equals(initialFormalType)) {
                SymbolTable.error(formal.type.ctx, formal.type.token,
                        "Class " + methodSymbol.getParent() + " overrides method " + methodSymbol +
                                " but changes type of formal parameter " + formalName +
                                " from " + initialFormalType +
                                " to " + actualFormalType);
                foundDifference = true;
            }
        }
        return !foundDifference;
    }

    @Override
    public ClassSymbol visit(ASTNode.ClassDef classDef) {
        classDef.features.forEach(feature -> feature.accept(this));
        return null;
    }

    @Override
    public ClassSymbol visit(ASTNode.Block block) {
        for (int i = 0; i < block.exprs.size() - 1; i++) {
            block.exprs.get(i).accept(this);
        }
        return block.exprs.getLast().accept(this);
    }

    @Override
    public ClassSymbol visit(ASTNode.Program program) {
        program.classes.forEach(classDef -> classDef.accept(this));
        return null;
    }
}
