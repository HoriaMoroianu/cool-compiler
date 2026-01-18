package cool.asmgen;

import cool.ast.ASTNode;
import cool.ast.ASTVisitor;
import cool.compiler.Compiler;
import cool.semantic.DefaultScope;
import cool.semantic.SymbolTable;
import cool.semantic.symbols.ClassSymbol;
import cool.semantic.symbols.IdSymbol;
import cool.semantic.symbols.MethodSymbol;
import org.stringtemplate.v4.ST;
import org.stringtemplate.v4.STGroupFile;

import java.util.*;

public class AsmGenVisitor implements ASTVisitor<ST> {
    private final STGroupFile templates = new STGroupFile("cool/asmgen/templates.stg");
    private final List<ST> objInitsST;
    private final List<ST> methodsST;

    private static int dispatchLabelCounter = 0;
    private static int condLabelCounter = 0;

    // Dictionaries to hold constants and their labels
    private final LinkedHashMap<String, Integer> stringConstants = new LinkedHashMap<>();
    private final LinkedHashMap<Integer, Integer> intConstants = new LinkedHashMap<>();

    // For local variable offsets and stack sizes
    private final Map<String, List<Integer>> localsOffsets = new HashMap<>(); // id -> list of offsets per scope level
    private int stackPushes = 1;                                         // number of pushes in current stack frame

    public AsmGenVisitor() {
        registerStringConstant(""); // Reserve label 0 for empty string
        int classCount = SymbolTable.PROGRAM_TYPES.size() - 1; // Exclude SELF_TYPE
        objInitsST = new ArrayList<>(classCount);
        methodsST = new ArrayList<>(classCount);
    }

    @Override
    public ST visit(ASTNode.IntLiteral intLiteral) {
        var literal = Integer.parseInt(intLiteral.token.getText());
        registerIntConstant(literal);
        return templates.getInstanceOf("literal").add("label", "int_const" + intConstants.get(literal));
    }

    @Override
    public ST visit(ASTNode.BoolLiteral boolLiteral) {
        var literal = boolLiteral.token.getText().equals("true") ? 1 : 0;
        return templates.getInstanceOf("literal").add("label", "bool_const" + literal);
    }

    @Override
    public ST visit(ASTNode.StringLiteral stringLiteral) {
        var literal = stringLiteral.token.getText();
        registerStringConstant(literal);
        return templates.getInstanceOf("literal").add("label", "str_const" + stringConstants.get(literal));
    }

    @Override
    public ST visit(ASTNode.UnaryMinus unaryMinus) {
        return templates.getInstanceOf("negate").add("e", unaryMinus.expr.accept(this));
    }

    @Override
    public ST visit(ASTNode.Not not) {
        return templates.getInstanceOf("not")
                .add("label", getNextCondLabel())
                .add("e", not.expr.accept(this));
    }

    @Override
    public ST visit(ASTNode.IsVoid isVoid) {
        return templates.getInstanceOf("isVoid")
                .add("label", getNextCondLabel())
                .add("e", isVoid.expr.accept(this));
    }

    @Override
    public ST visit(ASTNode.Arithmetic arithmetic) {
        var op = switch (arithmetic.token.getText()) {
            case "+" -> "add";
            case "-" -> "sub";
            case "*" -> "mul";
            case "/" -> "div";
            default -> null;
        };
        return templates.getInstanceOf("arithmetic")
                .add("op", op)
                .add("e1", arithmetic.left.accept(this))
                .add("e2", arithmetic.right.accept(this));
    }

    @Override
    public ST visit(ASTNode.Relational relational) {
        if (relational.token.getText().equals("=")) {
            return templates.getInstanceOf("equality")
                    .add("label", getNextCondLabel())
                    .add("e1", relational.left.accept(this))
                    .add("e2", relational.right.accept(this));
        }
        var op = switch (relational.token.getText()) {
            case "<"  -> "blt";
            case "<=" -> "ble";
            default   -> null;
        };
        return templates.getInstanceOf("relational")
                .add("op", op)
                .add("label", getNextCondLabel())
                .add("e1", relational.left.accept(this))
                .add("e2", relational.right.accept(this));
    }

    @Override
    public ST visit(ASTNode.Id id) {
        if (id.token.getText().equals("self")) {
            return new ST("    move    $a0 $s0"); // Load self into $a0 (INLINE TEMPLATE)
        }

        var idSymbol = (IdSymbol) id.scope.lookup(id.token.getText());

        switch (id.scope.geIdMemoryScope(idSymbol.getName())) {
            case ClassSymbol classSymbol -> {
                var offset = classSymbol.attributeOffsets.get(idSymbol.getName());
                return new ST("    lw      $a0 <offset>($s0)")
                        .add("offset", (offset + 3) * 4); // +3 for header, *4 for word size (INLINE TEMPLATE)
            }
            case MethodSymbol methodSymbol -> {
                var offset = methodSymbol.formalsOffsets.get(idSymbol.getName());
                return new ST("    lw      $a0 <offset>($fp)")
                        .add("offset", (offset + 3) * 4); // +3 for ra fp and saved s0, *4 for word size (INLINE TEMPLATE)
            }
            case DefaultScope defaultScope -> {
                var offsetList = localsOffsets.get(idSymbol.getName());
                var offset = offsetList.getLast() * -4; // relative to $fp
                return new ST("    lw      $a0 <offset>($fp)")
                        .add("offset", offset); // (INLINE TEMPLATE)
            }
            default -> {
                return null;
            }
        }
    }

    @Override
    public ST visit(ASTNode.Type type) {
        return null;
    }

    @Override
    public ST visit(ASTNode.New neww) {
        var typeName = neww.type.token.getText();
        if (typeName.equals("SELF_TYPE")) {
            return templates.getInstanceOf("newSelfType");
        }
        return templates.getInstanceOf("explicitNew").add("className", typeName);
    }

    @Override
    public ST visit(ASTNode.Assign assign) {
        var idSymbol = (IdSymbol) assign.id.scope.lookup(assign.id.token.getText());
        switch (assign.id.scope.geIdMemoryScope(idSymbol.getName())) {
            case ClassSymbol classSymbol -> {
                var offset = classSymbol.attributeOffsets.get(idSymbol.getName());
                return templates.getInstanceOf("assignAtOffset")
                        .add("initExpr", assign.expr.accept(this))
                        .add("offset", (offset + 3) * 4) // +3 for header, *4 for word size
                        .add("reg", "$s0"); // heap
            }
            case MethodSymbol methodSymbol -> {
                var offset = methodSymbol.formalsOffsets.get(idSymbol.getName());
                return templates.getInstanceOf("assignAtOffset")
                        .add("initExpr", assign.expr.accept(this))
                        .add("offset", (offset + 3) * 4) // +3 for ra fp and saved s0, *4 for word size
                        .add("reg", "$fp"); // stack frame
            }
            case DefaultScope defaultScope -> {
                var offsetList = localsOffsets.get(idSymbol.getName());
                var offset = offsetList.getLast() * -4; // relative to $fp
                return templates.getInstanceOf("assignAtOffset")
                        .add("initExpr", assign.expr.accept(this))
                        .add("offset", offset) // relative to $fp
                        .add("reg", "$fp"); // stack frame
            }
            default -> {
                return null;
            }
        }
    }

    @Override
    public ST visit(ASTNode.If iff) {
        return templates.getInstanceOf("if")
                .add("label", getNextCondLabel())
                .add("cond", iff.cond.accept(this))
                .add("th", iff.thenBranch.accept(this))
                .add("el", iff.elseBranch.accept(this));
    }

    @Override
    public ST visit(ASTNode.While whilee) {
        return templates.getInstanceOf("while")
                .add("label", getNextCondLabel())
                .add("cond", whilee.cond.accept(this))
                .add("body", whilee.body.accept(this));
    }

    @Override
    public ST visit(ASTNode.BranchCase branchCase) {
        var typeName = branchCase.type.token.getText();
        var classSymbol = SymbolTable.PROGRAM_TYPES.get(typeName);

        return templates.getInstanceOf("caseBranch")
                .add("classTag1", classSymbol.index)
                .add("classTag2", classSymbol.maxIndexInSubtree)
                .add("label", getNextCondLabel())
                .add("body", branchCase.body.accept(this));
    }

    @Override
    public ST visit(ASTNode.Case casee) {
        var caseLabel = getNextCondLabel();
        var filename = Compiler.getFileName(casee.ctx);
        registerStringConstant(filename);

        var caseST = templates.getInstanceOf("case")
                .add("caseLabel", caseLabel)
                .add("cond", casee.expr.accept(this))
                .add("filename", "str_const" + stringConstants.get(filename))
                .add("lineNumber", casee.ctx.getStart().getLine());

        caseST.add("offset", stackPushes * -4); // relative to $fp
        stackPushes++; // for case expr value on stack

        var sortedBranches = new ArrayList<>(casee.branchCases);
        sortedBranches.sort(
                Comparator.comparing((ASTNode.BranchCase branch) -> {
                    var typeName = branch.type.token.getText();
                    var classSymbol = SymbolTable.PROGRAM_TYPES.get(typeName);
                    return classSymbol.index;
                }).reversed()
        );

        for (var branch : sortedBranches) {
            var localName = branch.id.token.getText();

            localsOffsets.putIfAbsent(localName, new ArrayList<>());
            var offsetsList = localsOffsets.get(localName);
            offsetsList.add(stackPushes - 1);

            caseST.add("branches", branch.accept(this).add("caseLabel", caseLabel));
        }

        stackPushes--;
        casee.branchCases.stream().map(branch -> branch.id.token.getText())
                .map(localsOffsets::get)
                .forEach(List::removeLast);
        return caseST;
    }

    @Override
    public ST visit(ASTNode.ExplicitCall explicitCall) {
        // Cgen for formal arguments and put them on stack in reverse order
        //  evaluate caller object
        //  call dispatch table
        var methodSymbol = (MethodSymbol) explicitCall.methodId.symbol;
        var classSymbol = methodSymbol.getClosestClass();

        var filename = Compiler.getFileName(explicitCall.methodId.ctx);
        registerStringConstant(filename);

        var dispatchTemplate = templates.getInstanceOf("dispatch")
                .add("label", getNextDispatchLabel())
                .add("lineNumber", explicitCall.methodId.token.getLine())
                .add("filename", "str_const" + stringConstants.get(filename))
                .add("methodOffset", classSymbol.methodOffsets.get(methodSymbol.getName()) * 4);

        var reversedArgs = new ArrayList<>(explicitCall.args);
        Collections.reverse(reversedArgs);

        reversedArgs.forEach(actualArg -> {
            var actualTemplate = templates.getInstanceOf("pushActual")
                    .add("argInstr", actualArg.accept(this));
            dispatchTemplate.add("prepare", actualTemplate);
        });

        if (explicitCall.atType != null) {
            dispatchTemplate.add("staticClass", explicitCall.atType.token.getText());
        }

        return dispatchTemplate.add("prepare", explicitCall.caller.accept(this));
    }

    @Override
    public ST visit(ASTNode.ImplicitCall implicitCall) {
        // Cgen for formal arguments and put them on stack in reverse order
        //  evaluate caller object
        //  call dispatch table
        var methodSymbol = (MethodSymbol) implicitCall.methodId.symbol;
        var classSymbol = methodSymbol.getClosestClass();

        var filename = Compiler.getFileName(implicitCall.methodId.ctx);
        registerStringConstant(filename);

        var dispatchTemplate = templates.getInstanceOf("dispatch")
                .add("label", getNextDispatchLabel())
                .add("lineNumber", implicitCall.methodId.token.getLine())
                .add("filename", "str_const" + stringConstants.get(filename))
                .add("methodOffset", classSymbol.methodOffsets.get(methodSymbol.getName()) * 4);

        var reversedArgs = new ArrayList<>(implicitCall.args);
        Collections.reverse(reversedArgs);

        reversedArgs.forEach(actualArg -> {
            var actualTemplate = templates.getInstanceOf("pushActual")
                    .add("argInstr", actualArg.accept(this));
            dispatchTemplate.add("prepare", actualTemplate);
        });

        return dispatchTemplate.add("prepare", "    move    $a0 $s0"); // Load self into $a0 (INLINE TEMPLATE)
    }

    @Override
    public ST visit(ASTNode.LocalLetDef localLetDef) {
        var offset = (stackPushes - 1) * -4; // relative to $fp
        var localST = templates.getInstanceOf("localPush")
                .add("offset", offset);

        if (localLetDef.initExpr != null) {
            return localST.add("initExpr", localLetDef.initExpr.accept(this));
        } else {
            return localST.add("initExpr", choseDefaultInit(localLetDef.type.token.getText()));
        }
    }

    private ST choseDefaultInit(String typeName) {
        // (INLINE TEMPLATE)
        return switch (typeName) {
            case "Int"      -> new ST("    la      $a0 int_const0");
            case "String"   -> new ST("    la      $a0 str_const0");
            case "Bool"     -> new ST("    la      $a0 bool_const0");
            default         -> new ST("    li      $a0 0");
        };
    }

    @Override
    public ST visit(ASTNode.Let let) {
        var letST = templates.getInstanceOf("let").add("localsSize", let.locals.size() * 4);

        for (var local : let.locals) {
            var localName = local.id.token.getText();

            localsOffsets.putIfAbsent(localName, new ArrayList<>());
            var offsetsList = localsOffsets.get(localName);
            offsetsList.add(stackPushes);

            stackPushes++; // each local takes one word
            letST.add("locals", local.accept(this));
        }

        letST.add("body", let.body.accept(this));

        stackPushes -= let.locals.size();
        let.locals.stream().map(local -> local.id.token.getText())
                .map(localsOffsets::get)
                .forEach(List::removeLast);
        return letST;
    }

    @Override
    public ST visit(ASTNode.AttributeDef attributeDef) {
        if (attributeDef.initExpr == null) {
            return null;
        }

        var attrName = attributeDef.id.token.getText();
        var classSymbol = (ClassSymbol)attributeDef.id.scope;
        var offset = classSymbol.attributeOffsets.get(attrName);

        return templates.getInstanceOf("assignAtOffset")
                .add("initExpr", attributeDef.initExpr.accept(this))
                .add("offset", (offset + 3) * 4) // +3 for header, *4 for word size
                .add("reg", "$s0"); // heap
    }

    @Override
    public ST visit(ASTNode.FormalDef formalDef) {
        return null;
    }

    @Override
    public ST visit(ASTNode.MethodDef methodDef) {
        var classSymbol = (ClassSymbol)methodDef.methodId.scope;
        return templates.getInstanceOf("methodDef")
                .add("methodLabel", classSymbol.getName() + "." + methodDef.methodId.token.getText())
                .add("instr", methodDef.body.accept(this))
                .add("popWords", methodDef.formals.isEmpty() ? null : methodDef.formals.size() * 4); // Pop formals from stack
    }

    @Override
    public ST visit(ASTNode.ClassDef classDef) {
        var className = classDef.classId.token.getText();
        var classSymbol = SymbolTable.PROGRAM_TYPES.get(className);

        // Generate code for init
        var callParentInitST = templates.getInstanceOf("callLabel")
                .add("label", classSymbol.getParent().getName() + "_init");

        var initST = templates.getInstanceOf("methodDef")
                .add("methodLabel", className + "_init")
                .add("instr", callParentInitST);

        classDef.features.stream().filter(f -> f instanceof ASTNode.AttributeDef)
                .map(f -> (ASTNode.AttributeDef) f)
                .map(attr -> attr.accept(this))
                .filter(Objects::nonNull)
                .forEach(instr -> initST.add("instr", instr));

        initST.add("instr", "    move    $a0 $s0"); // Return self (INLINE TEMPLATE)
        objInitsST.add(initST);

        // Generate code for methods
        classDef.features.stream().filter(f -> f instanceof ASTNode.MethodDef)
                .map(f -> (ASTNode.MethodDef) f)
                .map(method -> method.accept(this))
                .filter(Objects::nonNull)
                .forEach(methodsST::add);

        return null;
    }

    @Override
    public ST visit(ASTNode.Block block) {
        return templates.getInstanceOf("sequence")
                .add("e", block.exprs.stream().map(expr -> expr.accept(this)).toList());
    }

    @Override
    public ST visit(ASTNode.Program program) {
        var progST = templates.getInstanceOf("program");
        annotateClassHierarchy();
        populateClassTables(progST);

        program.classes.forEach(classDef -> classDef.accept(this));
        progST.add("methods", templates.getInstanceOf("sequence").add("e", objInitsST));
        progST.add("methods", templates.getInstanceOf("sequence").add("e", methodsST));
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
        progST.add("intTag", SymbolTable.INT.index);
        progST.add("stringTag", SymbolTable.STRING.index);
        progST.add("boolTag", SymbolTable.BOOL.index);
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
            template.add("stringTag", SymbolTable.STRING.index);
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
            template.add("intTag", SymbolTable.INT.index);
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

    private int getNextDispatchLabel() {
        return dispatchLabelCounter++;
    }

    private int getNextCondLabel() {
        return condLabelCounter++;
    }
}
