package cool.semantic;

import java.io.File;
import java.util.*;

import cool.ast.ASTNode;
import cool.semantic.symbols.*;
import org.antlr.v4.runtime.*;

import cool.compiler.Compiler;
import cool.parser.CoolParser;

public class SymbolTable {
    public static ClassSymbol OBJECT;
    public static ClassSymbol IO;
    public static ClassSymbol INT;
    public static ClassSymbol STRING;
    public static ClassSymbol BOOL;
    public static ClassSymbol SELF_TYPE;

    public static final Map<String, ClassSymbol> PROGRAM_TYPES = new HashMap<>();

    private static boolean semanticErrors;
    private static final Set<String> INVALID_INHERITANCE = Set.of("Int", "String", "Bool", "SELF_TYPE");
    private static final Set<String> INVALID_REDEFINITIONS = Set.of("Object", "IO", "Int", "String", "Bool");

    public static void defineBasicClasses() {
        // TESTER KEEPS STATIC VARIABLES ACROSS RUNS
        semanticErrors = false;
        PROGRAM_TYPES.clear();

        // Create basic classes
        OBJECT = new ClassSymbol("Object", null);
        IO = new ClassSymbol("IO", OBJECT);
        INT = new ClassSymbol("Int", OBJECT);
        STRING = new ClassSymbol("String", OBJECT);
        BOOL = new ClassSymbol("Bool", OBJECT);
        SELF_TYPE = new ClassSymbol("SELF_TYPE", null);

        // Add basic classes to the global scope
        OBJECT.add(IO);
        OBJECT.add(INT);
        OBJECT.add(STRING);
        OBJECT.add(BOOL);

        // Register basic classes in PROGRAM_TYPES
        PROGRAM_TYPES.put("Object", OBJECT);
        PROGRAM_TYPES.put("IO", IO);
        PROGRAM_TYPES.put("Int", INT);
        PROGRAM_TYPES.put("String", STRING);
        PROGRAM_TYPES.put("Bool", BOOL);
        PROGRAM_TYPES.put("SELF_TYPE", SELF_TYPE);

        // Add methods to Object class
        OBJECT.add(new MethodSymbol("_abort", OBJECT, OBJECT));
        OBJECT.add(new MethodSymbol("_type_name", OBJECT, STRING));
        OBJECT.add(new MethodSymbol("_copy", OBJECT, SELF_TYPE));

        // Add methods to IO class
        var outStringMethod = new MethodSymbol("_out_string", IO, SELF_TYPE);
        outStringMethod.add(new IdSymbol("x", STRING));
        IO.add(outStringMethod);

        var outIntMethod = new MethodSymbol("_out_int", IO, SELF_TYPE);
        outIntMethod.add(new IdSymbol("x", INT));
        IO.add(outIntMethod);

        IO.add(new MethodSymbol("_in_string", IO, STRING));
        IO.add(new MethodSymbol("_in_int", IO, INT));

        // Add methods to String class
        STRING.add(new MethodSymbol("_length", STRING, INT));

        var concatMethod = new MethodSymbol("_concat", STRING, STRING);
        concatMethod.add(new IdSymbol("s", STRING));
        STRING.add(concatMethod);

        var substrMethod = new MethodSymbol("_substr", STRING, STRING);
        substrMethod.add(new IdSymbol("i", INT));
        substrMethod.add(new IdSymbol("l", INT));
        STRING.add(substrMethod);
    }

    public static void solveClassHierarchy(ASTNode.Program program) {
        Map<String, ASTNode.ClassDef> symbolsMap = new HashMap<>();     // class name -> class AST node
        Map<String, String> inheritanceMap = new LinkedHashMap<>();     // class name -> parent name

        // Visit all classes to populate symbolsMap and inheritanceMap
        program.classes.forEach(classDef -> visitClass(classDef, inheritanceMap, symbolsMap));

        for (String className : inheritanceMap.keySet()) {
            var parentName = inheritanceMap.get(className);
            var classDef = symbolsMap.get(className);

            // Check for undefined parent class
            if (!symbolsMap.containsKey(parentName) && !INVALID_REDEFINITIONS.contains(parentName)) {
                assert classDef.parentType != null;
                error(classDef.classId.ctx, classDef.parentType.token,
                        "Class " + className + " has undefined parent " + parentName);
                parentName = "Object";
            }

            if (parentName.equals("Object")) {
                // No need to set parent for basic classes
                continue;
            }

            // Temporarily remove the class from the OBJECT scope to avoid lookup issues
            OBJECT.removeSymbol(className);
            var classSymbol = (ClassSymbol) classDef.classId.symbol;
            var parentSymbol = parentName.equals("IO") ? (ClassSymbol) OBJECT.lookup("IO") :
                    (ClassSymbol) symbolsMap.get(parentName).classId.symbol;

            // Check for inheritance cycles
            var cyclePath = parentSymbol.hasCycle(classSymbol);
            if (cyclePath != null) {
                for (var currName : cyclePath) {
                    var currDef = symbolsMap.get(currName);
                    error(currDef.classId.ctx, currDef.classId.token, "Inheritance cycle for class " + currName);
                }
                continue;
            }

            // Set the correct link between child and parent
            parentSymbol.add(classSymbol);
            classSymbol.setParent(parentSymbol);
        }
    }

    public static void visitClass(ASTNode.ClassDef classDef,
                                  Map<String, String> inheritanceMap,
                                  Map<String, ASTNode.ClassDef> symbolsMap) {

        var classId = classDef.classId;
        var className = classId.token.getText();

        // Check for illegal class name SELF_TYPE
        if (className.equals("SELF_TYPE")) {
            error(classId.ctx, classId.token, "Class has illegal name SELF_TYPE");
            return;
        }

        // Check for redefinition of basic classes
        if (INVALID_REDEFINITIONS.contains(className)) {
            error(classId.ctx, classId.token, "Class " + className + " is redefined");
            return;
        }

        if (classDef.parentType != null) {
            // Parent class is explicitly defined
            var parentName = classDef.parentType.token.getText();
            inheritanceMap.put(className, parentName);

            // Check for illegal inheritance
            if (INVALID_INHERITANCE.contains(parentName)) {
                error(classId.ctx, classDef.parentType.token, "Class " + className + " has illegal parent " + parentName);
                inheritanceMap.put(className, "Object");
            }
        }

        // Create a new ClassSymbol with parent as object
        var classSymbol = new ClassSymbol(className, OBJECT);
        inheritanceMap.putIfAbsent(className, "Object");

        // Try to add the class to the global scope
        if (!OBJECT.add(classSymbol)) {
            error(classId.ctx, classId.token, "Class " + className + " is redefined");
        }

        // Link the AST node to the symbol
        classId.setSymbol(classSymbol);
        classId.setScope(classSymbol);
        symbolsMap.put(className, classDef);
        PROGRAM_TYPES.put(className, classSymbol);
    }

    public static void checkForMain() {
        var mainClass = PROGRAM_TYPES.get("Main");
        if (mainClass == null) {
            System.err.println("Semantic error: Class Main is not defined");
            semanticErrors = true;
            return;
        }

        var mainMethod = mainClass.lookup("_main");
        if (mainMethod == null) {
            System.err.println("Semantic error: No method main in class Main");
            semanticErrors = true;
        }
    }

    /**
     * Displays a semantic error message.
     * 
     * @param ctx Used to determine the enclosing class context of this error,
     *            which knows the file name in which the class was defined.
     * @param info Used for line and column information.
     * @param str The error message.
     */
    public static void error(ParserRuleContext ctx, Token info, String str) {
        while (! (ctx.getParent() instanceof CoolParser.ProgramContext))
            ctx = ctx.getParent();
        
        String message = "\"" + new File(Compiler.fileNames.get(ctx)).getName()
                + "\", line " + info.getLine()
                + ":" + (info.getCharPositionInLine() + 1)
                + ", Semantic error: " + str;
        
        System.err.println(message);
        semanticErrors = true;
    }
    
    public static boolean hasSemanticErrors() {
        return semanticErrors;
    }
}
