package cool.semantic.symbols;

import cool.semantic.Scope;

import java.util.LinkedHashMap;
import java.util.Map;

public class MethodSymbol extends IdSymbol implements Scope {
    private final Scope parent;
    // Formal parameters of the method ?
    private final Map<String, Symbol> symbols = new LinkedHashMap<>();
    private final Map<String, Integer> formalsOffsets = new LinkedHashMap<>(); // formal name -> offset in the stack frame

    public MethodSymbol(String name, Scope parent) {
        super(name);
        this.parent = parent;
    }

    public MethodSymbol(String name, Scope parent, ClassSymbol returnType) {
        super(name, returnType);
        this.parent = parent;
    }

    public Map<String, Symbol> getFormals() {
        return symbols;
    }

    public void populateFormalsOffsets() {
        if (!formalsOffsets.isEmpty()) {
            return;
        }
        symbols.values().forEach(formal ->
                formalsOffsets.put(formal.getName(), formalsOffsets.size()));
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

    @Override
    public Scope getParent() {
        return parent;
    }

    @Override
    public ClassSymbol getClosestClass() {
        return parent != null ? parent.getClosestClass() : null;
    }

    @Override
    public Scope geIdMemoryScope(String idName) {
        return symbols.containsKey(idName) ? this : parent.geIdMemoryScope(idName);
    }

    // Remove the '_' prefix that distinguishes method symbols from id symbols
    @Override
    public String toString() {
        return name.substring(1);
    }
}
