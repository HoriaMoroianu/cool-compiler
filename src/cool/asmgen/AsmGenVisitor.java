package cool.asmgen;

import cool.ast.ASTNode;
import cool.ast.ASTVisitor;
import cool.semantic.SymbolTable;
import cool.semantic.symbols.ClassSymbol;
import cool.semantic.symbols.IdSymbol;
import org.stringtemplate.v4.ST;
import org.stringtemplate.v4.STGroupFile;

import java.util.*;

public class AsmGenVisitor implements ASTVisitor<ST> {
    private final STGroupFile templates = new STGroupFile("cool/asmgen/templates.stg");

    // Dictionaries to hold constants and their labels
    private final LinkedHashMap<String, Integer> stringConstants = new LinkedHashMap<>();
    private final LinkedHashMap<Integer, Integer> intConstants = new LinkedHashMap<>();

    public AsmGenVisitor() {
        registerStringConstant(""); // Reserve label 0 for empty string
    }

    @Override
    public ST visit(ASTNode.IntLiteral intLiteral) {
        registerIntConstant(Integer.parseInt(intLiteral.token.getText()));
        return null;
    }

    @Override
    public ST visit(ASTNode.BoolLiteral boolLiteral) {
        return null;
    }

    @Override
    public ST visit(ASTNode.StringLiteral stringLiteral) {
        registerStringConstant(stringLiteral.token.getText());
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
        var progST = templates.getInstanceOf("program");
        annotateClassHierarchy();
        populateClassTables(progST);

        progST.add("intConstants", getIntConstantsST());
        progST.add("stringConstants", getStringConstantsST());
        return progST;
    }

    private void populateClassTables(ST progST) {
        var classNames = templates.getInstanceOf("sequence");
        var classObjects = templates.getInstanceOf("sequence");
        var protObjects = templates.getInstanceOf("sequence");
        var dispTables = templates.getInstanceOf("sequence");

        for (var className : stringConstants.keySet()) {
            if (className.isEmpty()) {
                continue;
            }

            // Table with class names
            ST nameTemplate = templates.getInstanceOf("classNameEntry");
            nameTemplate.add("label", stringConstants.get(className));
            classNames.add("e", nameTemplate);

            // Table with prot/init labels
            ST objTemplate = templates.getInstanceOf("classObjEntry");
            objTemplate.add("className", className);
            classObjects.add("e", objTemplate);

            // Dispatch tables
            dispTables.add("e", getDispTableTemplate(className));

            if (SymbolTable.BASIC_CLASSES.contains(className)) {
                continue; // Basic classes prototypes are handled separately
            }

            // Prototype objects
            protObjects.add("e", getProtTemplate(className));
        }
        progST.add("classNameTab", classNames);
        progST.add("classObjTab", classObjects);
        progST.add("protObjects", protObjects);
        progST.add("dispTabs", dispTables);
    }

    private ST getProtTemplate(String className) {
        ST protTemplate = templates.getInstanceOf("protObject");
        var classSymbol = SymbolTable.PROGRAM_TYPES.get(className);
        protTemplate.add("className", className);
        protTemplate.add("classTag", classSymbol.index);
        protTemplate.add("objectSize", 3 + classSymbol.attributeOffsets.size());
        classSymbol.attributeOffsets.keySet().forEach(attrName -> {
            var attribute = (IdSymbol) classSymbol.lookup(attrName);
            var defaultValueLabel = switch (attribute.getType().getName()) {
                case "Int"      -> "int_const0";
                case "String"   -> "str_const0";
                case "Bool"     -> "bool_const0";
                default         -> 0; // null for objects
            };
            protTemplate.add("attributes",
                    templates.getInstanceOf("attrEntry")
                            .add("attr", defaultValueLabel));
        });
        return protTemplate;
    }

    private ST getDispTableTemplate(String className) {
        ST dispTableTemplate = templates.getInstanceOf("dispTable");
        dispTableTemplate.add("className", className);
        var classSymbol = SymbolTable.PROGRAM_TYPES.get(className);
        classSymbol.methodOffsets.keySet().forEach(methodName -> {
            ST methodEntry = templates.getInstanceOf("methodEntry");
            String definingClass = classSymbol.getDefiningClassName(methodName);
            methodEntry.add("className", definingClass);
            methodEntry.add("methodName", methodName.substring(1)); // Remove leading _
            dispTableTemplate.add("methods", methodEntry);
        });
        return dispTableTemplate;
    }

    private ST getStringConstantsST() {
        ST strings = templates.getInstanceOf("sequence");
        for (var entry : stringConstants.entrySet()) {
            ST template = templates.getInstanceOf("stringConstant");
            String string = entry.getKey();
            int sizeInWords = 5 + string.length() / 4; // Round up to nearest word

            template.add("label", entry.getValue());
            template.add("str", string);
            template.add("strSizeLabel", intConstants.get(string.length()));
            template.add("size", sizeInWords);
            strings.add("e", template);
        }
        return strings;
    }

    private ST getIntConstantsST() {
        ST ints = templates.getInstanceOf("sequence");
        for (var entry : intConstants.entrySet()) {
            ST template = templates.getInstanceOf("intConstant");
            template.add("label", entry.getValue());
            template.add("value", entry.getKey());
            ints.add("e", template);
        }
        return ints;
    }

    private void annotateClassHierarchy() {
        Set<ClassSymbol> visited = new HashSet<>();
        Stack<ClassSymbol> stack = new Stack<>();
        stack.push(SymbolTable.OBJECT);

        int classIndex = 0;

        while (!stack.isEmpty()) {
            var classSymbol = stack.pop();
            var currentClassName = classSymbol.getName();

            if (visited.contains(classSymbol)) {
                // Update max index in subtree after processing children (for case statements)
                classSymbol.maxIndexInSubtree = classIndex - 1;
                continue;
            }

            // Assign index and record name constants
            visited.add(classSymbol);
            classSymbol.index = classIndex++;
            registerStringConstant(currentClassName);

            // Extract children, methods, and attributes of the class from its symbol record
            classSymbol.extractSymbols();

            // Update inherited attributes and methods for the current class
            var children = classSymbol.getChildren();

            // Add own methods as inherited methods
            classSymbol.getMethods().forEach(method ->
                    classSymbol.addInheritedMethod(method.getName(), currentClassName));

            // Propagate all inherited methods to children
            classSymbol.methodOffsets.keySet().forEach(methodName -> {
                children.forEach(child ->
                        child.addInheritedMethod(methodName, classSymbol.getDefiningClassName(methodName)));
            });

            // Add own attributes as inherited attributes
            classSymbol.getAttributes().forEach(attribute ->
                    classSymbol.addInheritedAttribute(attribute.getName(), currentClassName));

            // Propagate all inherited attributes to children
            classSymbol.attributeOffsets.keySet().forEach(attrName -> {
                children.forEach(child ->
                        child.addInheritedAttribute(attrName, classSymbol.getDefiningClassName(attrName)));
            });

            Collections.reverse(children);  // Reverse to maintain original order when pushing to stack
            stack.push(classSymbol);        // Push parent back to stack to process after children
            children.forEach(stack::push);
        }
    }

    private void registerStringConstant(String string) {
        if (stringConstants.containsKey(string)) {
            return;
        }
        stringConstants.put(string, stringConstants.size());
        registerIntConstant(string.length());
    }

    private void registerIntConstant(int value) {
        intConstants.putIfAbsent(value, intConstants.size());
    }
}
