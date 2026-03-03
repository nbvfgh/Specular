package specular.postgres;

import specular.postgres.ast.PostgresAggregate;
import specular.postgres.ast.PostgresBetweenOperation;
import specular.postgres.ast.PostgresBinaryLogicalOperation;
import specular.postgres.ast.PostgresCastOperation;
import specular.postgres.ast.PostgresCollate;
import specular.postgres.ast.PostgresColumnReference;
import specular.postgres.ast.PostgresColumnValue;
import specular.postgres.ast.PostgresConstant;
import specular.postgres.ast.PostgresExpression;
import specular.postgres.ast.PostgresFunction;
import specular.postgres.ast.PostgresInOperation;
import specular.postgres.ast.PostgresLikeOperation;
import specular.postgres.ast.PostgresOrderByTerm;
import specular.postgres.ast.PostgresPOSIXRegularExpression;
import specular.postgres.ast.PostgresPostfixOperation;
import specular.postgres.ast.PostgresPostfixText;
import specular.postgres.ast.PostgresPrefixOperation;
import specular.postgres.ast.PostgresSelect;
import specular.postgres.ast.PostgresSelect.PostgresFromTable;
import specular.postgres.ast.PostgresSelect.PostgresSubquery;
import specular.postgres.ast.PostgresSimilarTo;
import specular.postgres.ast.PostgresTableReference;

public final class PostgresExpectedValueVisitor implements PostgresVisitor {

    private final StringBuilder sb = new StringBuilder();
    private static final int NR_TABS = 0;

    private void print(PostgresExpression expr) {
        PostgresToStringVisitor v = new PostgresToStringVisitor();
        v.visit(expr);
        for (int i = 0; i < NR_TABS; i++) {
            sb.append("\t");
        }
        sb.append(v.get());
        sb.append(" -- ");
        sb.append(expr.getExpectedValue());
        sb.append("\n");
    }

    // @Override
    // public void visit(PostgresExpression expr) {
    // nrTabs++;
    // try {
    // super.visit(expr);
    // } catch (IgnoreMeException e) {
    //
    // }
    // nrTabs--;
    // }

    @Override
    public void visit(PostgresConstant constant) {
        print(constant);
    }

    @Override
    public void visit(PostgresPostfixOperation op) {
        print(op);
        visit(op.getExpression());
    }

    public String get() {
        return sb.toString();
    }

    @Override
    public void visit(PostgresColumnValue c) {
        print(c);
    }

    @Override
    public void visit(PostgresPrefixOperation op) {
        print(op);
        visit(op.getExpression());
    }

    @Override
    public void visit(PostgresColumnReference column) {
        print(column);
    }

    @Override
    public void visit(PostgresTableReference tb) {
    }

    @Override
    public void visit(PostgresSelect op) {
        visit(op.getWhereClause());
    }

    @Override
    public void visit(PostgresOrderByTerm op) {

    }

    @Override
    public void visit(PostgresFunction f) {
        print(f);
        for (int i = 0; i < f.getArguments().length; i++) {
            visit(f.getArguments()[i]);
        }
    }

    @Override
    public void visit(PostgresCastOperation cast) {
        print(cast);
        visit(cast.getExpression());
    }

    @Override
    public void visit(PostgresBetweenOperation op) {
        print(op);
        visit(op.getExpr());
        visit(op.getLeft());
        visit(op.getRight());
    }

    @Override
    public void visit(PostgresInOperation op) {
        print(op);
        visit(op.getExpr());
        for (PostgresExpression right : op.getListElements()) {
            visit(right);
        }
    }

    @Override
    public void visit(PostgresPostfixText op) {
        print(op);
        visit(op.getExpr());
    }

    @Override
    public void visit(PostgresAggregate op) {
        print(op);
        for (PostgresExpression expr : op.getArgs()) {
            visit(expr);
        }
    }

    @Override
    public void visit(PostgresSimilarTo op) {
        print(op);
        visit(op.getString());
        visit(op.getSimilarTo());
        if (op.getEscapeCharacter() != null) {
            visit(op.getEscapeCharacter());
        }
    }

    @Override
    public void visit(PostgresPOSIXRegularExpression op) {
        print(op);
        visit(op.getString());
        visit(op.getRegex());
    }

    @Override
    public void visit(PostgresCollate op) {
        print(op);
        visit(op.getExpr());
    }

    @Override
    public void visit(PostgresFromTable from) {
        print(from);
    }

    @Override
    public void visit(PostgresSubquery subquery) {
        print(subquery);
    }

    @Override
    public void visit(PostgresBinaryLogicalOperation op) {
        print(op);
        visit(op.getLeft());
        visit(op.getRight());
    }

    @Override
    public void visit(PostgresLikeOperation op) {
        print(op);
        visit(op.getLeft());
        visit(op.getRight());
    }

}
