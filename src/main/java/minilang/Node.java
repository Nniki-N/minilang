package minilang;

import java.util.List;

public sealed interface Node {
    record Program(List<Stmt> stmts) implements Node {
    }

    sealed interface Stmt extends Node {
        record Assign(String name, Expr value) implements Stmt {
        }

        record If(Expr cond, Stmt thenBranch, Stmt elseBranch) implements Stmt {
        }

        record While(Expr cond, Stmt body) implements Stmt {
        }

        record Block(List<Stmt> stmts) implements Stmt {
        }

        record FunDef(String name, List<String> params, Stmt body) implements Stmt {
        }

        record Return(Expr value) implements Stmt {
        }

        record ExprStmt(Expr expr) implements Stmt {
        }
    }


    sealed interface Expr extends Node {
        record NumberLit(double value) implements Expr {
        }

        record BoolLit(boolean value) implements Expr {
        }

        record Var(String name) implements Expr {
        }

        record BinOp(String op, Expr left, Expr right) implements Expr {
        }

        record UnaryOp(String op, Expr operand) implements Expr {
        }

        record Call(String name, List<Expr> args) implements Expr {
        }
    }
}
