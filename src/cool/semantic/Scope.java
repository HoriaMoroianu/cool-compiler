package cool.semantic;

import cool.semantic.symbols.ClassSymbol;
import cool.semantic.symbols.Symbol;

public interface Scope {
    /**
     * @param sym symbol to add in the scope
     * @return {@code true} if the symbol was added successfully, {@code false} if a symbol with the same name already exists in the scope
     */
    public boolean add(Symbol sym);

    /**
     * @param name name of the symbol to look up in the scope or in its parent scopes
     * @return the symbol with the given name, or {@code null} if no such symbol is found
     */
    public Symbol lookup(String name);

    /**
     * @return the parent scope of this scope, or {@code null} if this scope has no parent
     */
    public Scope getParent();

    /**
     * @return the closest class scope (the class that contains this scope), or {@code null} if this scope is not inside a class
     */
    public ClassSymbol getClosestClass();

    public Scope geIdMemoryScope(String idName);
}
