package minilang;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Walks the AST and executes each node.
// All values are either Double or Boolean at runtime.
public final class Interpreter {

    private final Environment global = new Environment();

    public Map<String, Object> run(final Node.Program program) {
        for (final Node.Stmt stmt : program.stmts()) {
            execStmt(stmt, global);
        }

        return new LinkedHashMap<>(global.localVars());
    }

    private void execStmt(final Node.Stmt stmt, final Environment env) {
        switch (stmt) {
            case Node.Stmt.FunDef def -> global.defineFunction(def);
            case Node.Stmt.Assign assign -> {
                final Object value = evalExpr(assign.value(), env);
                env.set(assign.name(), value);
            }
            case Node.Stmt.If ifStmt -> {
                final boolean conditionIsTrue = isTruthy(evalExpr(ifStmt.cond(), env));

                if (conditionIsTrue) {
                    execStmt(ifStmt.thenBranch(), env);
                } else {
                    final boolean hasElseBranch = ifStmt.elseBranch() != null;

                    if (hasElseBranch) {
                        execStmt(ifStmt.elseBranch(), env);
                    }
                }
            }
            case Node.Stmt.While whileStmt -> {
                while (isTruthy(evalExpr(whileStmt.cond(), env))) {
                    execStmt(whileStmt.body(), env);
                }
            }
            case Node.Stmt.Block block -> {
                for (final Node.Stmt s : block.stmts()) {
                    execStmt(s, env);
                }
            }
            case Node.Stmt.Return ret -> {
                final boolean hasValue = ret.value() != null;
                final Object returnValue = hasValue ? evalExpr(ret.value(), env) : null;
                throw new ReturnException(returnValue);
            }
            case Node.Stmt.ExprStmt exprStmt -> evalExpr(exprStmt.expr(), env);
        }
    }

    private Object evalExpr(final Node.Expr expr, final Environment env) {
        return switch (expr) {
            case Node.Expr.NumberLit n -> n.value();
            case Node.Expr.BoolLit b -> b.value();
            case Node.Expr.Var v -> env.get(v.name());
            case Node.Expr.UnaryOp u -> evalUnaryOp(u, env);
            case Node.Expr.BinOp bin -> evalBinOp(bin, env);
            case Node.Expr.Call call -> evalCall(call, env);
        };
    }

    private Object evalUnaryOp(final Node.Expr.UnaryOp u, final Environment env) {
        final Object operand = evalExpr(u.operand(), env);
        return switch (u.op()) {
            case "-" -> -toDouble(operand);
            case "!" -> !isTruthy(operand);
            default -> throw new LangException("Unknown unary operator: " + u.op());
        };
    }

    private Object evalBinOp(final Node.Expr.BinOp bin, final Environment env) {
        if (bin.op().equals("&&")) {
            final boolean leftIsTrue = isTruthy(evalExpr(bin.left(), env));
            final boolean rightIsTrue = isTruthy(evalExpr(bin.right(), env));

            return leftIsTrue && rightIsTrue;
        }
        if (bin.op().equals("||")) {
            final boolean leftIsTrue = isTruthy(evalExpr(bin.left(), env));
            final boolean rightIsTrue = isTruthy(evalExpr(bin.right(), env));

            return leftIsTrue || rightIsTrue;
        }

        final Object left = evalExpr(bin.left(), env);
        final Object right = evalExpr(bin.right(), env);

        return switch (bin.op()) {
            case "+" -> toDouble(left) + toDouble(right);
            case "-" -> toDouble(left) - toDouble(right);
            case "*" -> toDouble(left) * toDouble(right);
            case "/" -> {
                final double divisor = toDouble(right);
                final boolean isDivisionByZero = divisor == 0.0;

                if (isDivisionByZero) {
                    throw new LangException("Division by zero");
                }

                yield toDouble(left) / divisor;
            }
            case "%" -> toDouble(left) % toDouble(right);
            case "==" -> valuesEqual(left, right);
            case "!=" -> !valuesEqual(left, right);
            case "<" -> toDouble(left) < toDouble(right);
            case "<=" -> toDouble(left) <= toDouble(right);
            case ">" -> toDouble(left) > toDouble(right);
            case ">=" -> toDouble(left) >= toDouble(right);
            default -> throw new LangException("Unknown binary operator: " + bin.op());
        };
    }

    private Object evalCall(final Node.Expr.Call call, final Environment env) {
        final Node.Stmt.FunDef def = global.getFunction(call.name());
        final int expectedArgs = def.params().size();
        final int actualArgs = call.args().size();
        final boolean wrongArgCount = expectedArgs != actualArgs;

        if (wrongArgCount) {
            throw new LangException(String.format("Function '%s' expects %d argument(s) but got %d", call.name(), expectedArgs, actualArgs));
        }

        // Each call gets a fresh scope so local variables do not leak to the caller
        final Environment callEnv = new Environment(global);
        final List<String> params = def.params();
        final List<Node.Expr> args = call.args();

        for (int i = 0; i < params.size(); i++) {
            callEnv.setLocal(params.get(i), evalExpr(args.get(i), env));
        }

        try {
            execStmt(def.body(), callEnv);
            return null;
        } catch (final ReturnException ret) {
            return ret.value;
        }
    }

    private double toDouble(final Object v) {
        if (v instanceof final Double d) {
            return d;
        } else if (v instanceof final Boolean b) {
            return b ? 1.0 : 0.0;
        }

        throw new LangException("Cannot convert value to number: " + v);
    }

    private boolean isTruthy(final Object v) {
        if (v instanceof final Boolean b) {
            return b;
        } else if (v instanceof final Double d) {
            return d != 0.0;
        }

        return v != null;
    }

    private boolean valuesEqual(final Object a, final Object b) {
        if (a instanceof Double da && b instanceof Double db) {
            return da.equals(db);
        } else if (a instanceof final Boolean ba && b instanceof final Boolean bb) {
            return ba.equals(bb);
        }

        try {
            return toDouble(a) == toDouble(b);
        } catch (final LangException e) {
            return false;
        }
    }

    public static String format(final Object value) {
        if (value instanceof Double d) {
            final boolean isWholeNumber = d == Math.floor(d) && !Double.isInfinite(d);

            if (isWholeNumber) {
                return String.valueOf(d.longValue());
            }

            return d.toString();
        } else if (value instanceof final Boolean b) {
            return b.toString();
        }

        return String.valueOf(value);
    }
}
