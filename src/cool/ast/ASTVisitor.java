package cool.ast;

public interface ASTVisitor<T> {
    T visit(ASTNode.IntLiteral intLiteral);
    T visit(ASTNode.BoolLiteral boolLiteral);
    T visit(ASTNode.StringLiteral stringLiteral);
    T visit(ASTNode.UnaryMinus unaryMinus);
    T visit(ASTNode.Not not);
    T visit(ASTNode.IsVoid isVoid);
    T visit(ASTNode.Arithmetic arithmetic);
    T visit(ASTNode.Relational relational);
    T visit(ASTNode.Id id);
    T visit(ASTNode.Type type);
    T visit(ASTNode.New neww);
    T visit(ASTNode.Assign assign);
    T visit(ASTNode.If iff);
    T visit(ASTNode.While whilee);
    T visit(ASTNode.BranchCase branchCase);
    T visit(ASTNode.Case casee);
    T visit(ASTNode.ExplicitCall explicitCall);
    T visit(ASTNode.ImplicitCall implicitCall);
    T visit(ASTNode.LocalLetDef localLetDef);
    T visit(ASTNode.Let let);
    T visit(ASTNode.AttributeDef attributeDef);
    T visit(ASTNode.FormalDef formalDef);
    T visit(ASTNode.MethodDef methodDef);
    T visit(ASTNode.ClassDef classDef);
    T visit(ASTNode.Block block);
    T visit(ASTNode.Program program);
}
