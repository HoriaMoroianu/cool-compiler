package cool.semantic.symbols;

import cool.semantic.Scope;

import java.util.*;

public class ClassSymbol extends Symbol implements Scope {
    private ClassSymbol parent;
    private final Map<String, Symbol> symbols = new LinkedHashMap<>();

    private final List<ClassSymbol> children = new ArrayList<>();
    private final List<MethodSymbol> methods = new ArrayList<>();
    private final List<IdSymbol> attributes = new ArrayList<>();

    public Integer index;
    public Integer maxIndexInSubtree;

    public LinkedHashMap<String, Integer> attributeOffsets = new LinkedHashMap<>(); // attribute name -> offset in the object prototype
    public List<String> attributeDefinitionClass = new ArrayList<>();               // the last class in the hierarchy that defined the attribute

    public LinkedHashMap<String, Integer> methodOffsets = new LinkedHashMap<>();    // method name -> offset in the dispatch table
    public List<String> methodDefinitionClass = new ArrayList<>();                  // the last class in the hierarchy that defined the method

    public ClassSymbol(String name, ClassSymbol parent) {
        super(name);
        this.parent = parent;
    }

    public List<String> hasCycle(ClassSymbol child) {
        if (this.name.equals(child.name)) {
            return new ArrayList<>(List.of(name));
        }

        if (parent == null) {
            return null;
        }

        var path = parent.hasCycle(child);
        if (path != null) {
            path.add(name);
            return path;
        }
        // No cycle found
        return null;
    }

    public boolean isSubtypeOf(ClassSymbol other) {
        if (other == null) {
            return false;
        }
        if (other.name.equals("Object") || this.equals(other)) {
            return true;
        }
        if (other.name.equals("SELF_TYPE")) {
            return false;
        }
        if (parent == null) {
            return false;
        }
        return parent.isSubtypeOf(other);
    }

    public ClassSymbol lowestUpperBound(ClassSymbol other) {
        // lub(SELF_TYPE c, SELF_TYPE c) = SELF_TYPE c
        if (this.name.equals("SELF_TYPE") && other.name.equals("SELF_TYPE") && this.parent.equals(other.parent)) {
            return this;
        }
        // lub (SELF_TYPE c, T) = lub(c, T)
        if (this.name.equals("SELF_TYPE")) {
            return this.parent.lowestUpperBound(other);
        }
        // lub (T, SELF_TYPE c) = lub(T, c)
        if (other.name.equals("SELF_TYPE")) {
            return this.lowestUpperBound(other.parent);
        }

        Set<ClassSymbol> thisAncestors = new HashSet<>();
        ClassSymbol current = this;
        while (current != null) {
            thisAncestors.add(current);
            current = current.getParent();
        }

        current = other;
        while (current != null) {
            if (thisAncestors.contains(current)) {
                return current;
            }
            current = current.getParent();
        }
        return null;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ClassSymbol other)) {
            return false;
        }
        return this.name.equals(other.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name);
    }

    @Override
    public boolean add(Symbol sym) {
        if (symbols.containsKey(sym.getName()))
            return false;

        symbols.put(sym.getName(), sym);
        return true;
    }

    @Override
    public Symbol lookup(String name) {
        var sym = symbols.get(name);
        if (sym != null)
            return sym;

        if (parent != null)
            return parent.lookup(name);

        return null;
    }

    public void extractSymbols() {
        for (var sym : symbols.values()) {
            if (sym instanceof ClassSymbol child) {
                children.add(child);
                continue;
            }
            if (sym instanceof MethodSymbol method) {
                methods.add(method);
                method.populateFormalsOffsets();
                continue;
            }
            var attr = (IdSymbol) sym;
            if (attr.name.equals("self")) {
                continue; // skip 'self' attribute
            }
            attributes.add(attr);
        }
    }

    public void addInheritedMethod(String methodName, String definingClassName) {
        addInheritedSymbol(methodOffsets, methodDefinitionClass, methodName, definingClassName);
    }

    public void addInheritedAttribute(String attrName, String definingClassName) {
        addInheritedSymbol(attributeOffsets, attributeDefinitionClass, attrName, definingClassName);
    }

    private void addInheritedSymbol(LinkedHashMap<String, Integer> symbolOffsets,
                                   List<String> symbolDefinitionClass,
                                   String symbolName,
                                   String definingClassName) {
        if (symbolOffsets.containsKey(symbolName)) {
            // Update defining class for inherited symbol
            var offset = symbolOffsets.get(symbolName);
            symbolDefinitionClass.set(offset, definingClassName);
            return;
        }

        // New inherited symbol
        int offset = symbolOffsets.size();
        symbolOffsets.put(symbolName, offset);
        symbolDefinitionClass.add(definingClassName);
    }

    public boolean isConcreteSelfType() {
        return this.name.equals("SELF_TYPE") && this.parent != null;
    }

    @Override
    public ClassSymbol getClosestClass() {
        return this;
    }

    @Override
    public Scope geIdMemoryScope(String idName) {
        return attributeOffsets.containsKey(idName) ? this : parent.geIdMemoryScope(idName);
    }

    @Override
    public ClassSymbol getParent() {
        return parent;
    }

    public void setParent(ClassSymbol parent) {
        this.parent = parent;
    }

    public Map<String, Symbol> getSymbols() {
        return symbols;
    }

    public void removeSymbol(String name) {
        symbols.remove(name);
    }

    public List<ClassSymbol> getChildren() { return children; }

    public List<MethodSymbol> getMethods() { return methods; }

    public List<IdSymbol> getAttributes() { return attributes; }

    public String getDefiningClassName(String symbolName) {
        if (attributeOffsets.containsKey(symbolName)) {
            var offset = attributeOffsets.get(symbolName);
            return attributeDefinitionClass.get(offset);
        }
        if (methodOffsets.containsKey(symbolName)) {
            var offset = methodOffsets.get(symbolName);
            return methodDefinitionClass.get(offset);
        }
        return null;
    }
}
