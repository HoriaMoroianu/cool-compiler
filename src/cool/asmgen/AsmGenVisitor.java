package cool.asmgen;

import cool.ast.ASTNode;
import cool.ast.ASTVisitor;
import org.stringtemplate.v4.ST;
import org.stringtemplate.v4.STGroupFile;

import java.util.LinkedHashMap;

public class AsmGenVisitor implements ASTVisitor<ST> {
    private final STGroupFile templates = new STGroupFile("cool/asmgen/templates.stg");

    // Maps to store constants with their assigned label numbers
    private final LinkedHashMap<String, Integer> stringConstants = new LinkedHashMap<>();
    private final LinkedHashMap<Integer, Integer> intConstants = new LinkedHashMap<>();

    @Override
    public ST visit(ASTNode.IntLiteral intLiteral) {
        return null;
    }

    @Override
    public ST visit(ASTNode.BoolLiteral boolLiteral) {
        return null;
    }

    @Override
    public ST visit(ASTNode.StringLiteral stringLiteral) {
        return null;
    }

    @Override
    public ST visit(ASTNode.UnaryMinus unaryMinus) {
        return null;
    }

    @Override
    public ST visit(ASTNode.Not not) {
        return null;
    }

    @Override
    public ST visit(ASTNode.IsVoid isVoid) {
        return null;
    }

    @Override
    public ST visit(ASTNode.Arithmetic arithmetic) {
        return null;
    }

    @Override
    public ST visit(ASTNode.Relational relational) {
        return null;
    }

    @Override
    public ST visit(ASTNode.Id id) {
        return null;
    }

    @Override
    public ST visit(ASTNode.Type type) {
        return null;
    }

    @Override
    public ST visit(ASTNode.New neww) {
        return null;
    }

    @Override
    public ST visit(ASTNode.Assign assign) {
        return null;
    }

    @Override
    public ST visit(ASTNode.If iff) {
        return null;
    }

    @Override
    public ST visit(ASTNode.While whilee) {
        return null;
    }

    @Override
    public ST visit(ASTNode.BranchCase branchCase) {
        return null;
    }

    @Override
    public ST visit(ASTNode.Case casee) {
        return null;
    }

    @Override
    public ST visit(ASTNode.ExplicitCall explicitCall) {
        return null;
    }

    @Override
    public ST visit(ASTNode.ImplicitCall implicitCall) {
        return null;
    }

    @Override
    public ST visit(ASTNode.LocalLetDef localLetDef) {
        return null;
    }

    @Override
    public ST visit(ASTNode.Let let) {
        return null;
    }

    @Override
    public ST visit(ASTNode.AttributeDef attributeDef) {
        return null;
    }

    @Override
    public ST visit(ASTNode.FormalDef formalDef) {
        return null;
    }

    @Override
    public ST visit(ASTNode.MethodDef methodDef) {
        return null;
    }

    @Override
    public ST visit(ASTNode.ClassDef classDef) {
        return null;
    }

    @Override
    public ST visit(ASTNode.Block block) {
        return null;
    }

    @Override
    public ST visit(ASTNode.Program program) {
        return templates.getInstanceOf("program");
    }
}
