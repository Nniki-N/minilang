package minilang;

import java.util.LinkedHashMap;
import java.util.Map;

// Variable lookup walks up the chain until found or throws if not defined.
// All function definitions share one global table regardless of scope depth.
public final class Environment {

    private final Environment parent;
    private final Map<String, Object> vars = new LinkedHashMap<>();
    private final Map<String, Node.Stmt.FunDef> functions;

    public Environment() {
        this.parent = null;
        this.functions = new LinkedHashMap<>();
    }

    public Environment(final Environment parent) {
        this.parent = parent;
        this.functions = parent.functions;
    }

    public void set(final String name, final Object value) {
        final Environment owningScope = findScope(name);

        // If the variable already exists in an outer scope, update it there
        final boolean existsInOuterScope = owningScope != null;

        if (existsInOuterScope) {
            owningScope.vars.put(name, value);
        } else {
            vars.put(name, value);
        }
    }

    public void setLocal(final String name, final Object value) {
        vars.put(name, value);
    }

    public Object get(final String name) {
        final Environment owningScope = findScope(name);
        final boolean isDefined = owningScope != null;

        if (isDefined) {
            return owningScope.vars.get(name);
        }

        throw new LangException("Undefined variable '" + name + "'");
    }

    public Map<String, Object> localVars() {
        return vars;
    }

    public void defineFunction(final Node.Stmt.FunDef def) {
        functions.put(def.name(), def);
    }

    public Node.Stmt.FunDef getFunction(final String name) {
        final Node.Stmt.FunDef def = functions.get(name);
        final boolean isUndefined = def == null;

        if (isUndefined) {
            throw new LangException("Undefined function '" + name + "'");
        }

        return def;
    }

    private Environment findScope(final String name) {
        if (vars.containsKey(name)) {
            return this;
        }

        final boolean hasParent = parent != null;

        if (hasParent) {
            return parent.findScope(name);
        }

        return null;
    }
}
