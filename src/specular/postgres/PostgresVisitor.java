package specular.postgres;

import java.util.List;

import specular.postgres.PostgresSchema.PostgresColumn;
import specular.postgres.PostgresSchema.PostgresDataType;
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
import specular.postgres.gen.PostgresExpressionGenerator;

public interface PostgresVisitor {

    void visit(PostgresConstant constant);

    void visit(PostgresPostfixOperation op);

    void visit(PostgresColumnValue c);

    void visit(PostgresColumnReference c);

    void visit(PostgresTableReference tb);

    void visit(PostgresPrefixOperation op);

    void visit(PostgresSelect op);

    void visit(PostgresOrderByTerm op);

    void visit(PostgresFunction f);

    void visit(PostgresCastOperation cast);

    void visit(PostgresBetweenOperation op);

    void visit(PostgresInOperation op);

    void visit(PostgresPostfixText op);

    void visit(PostgresAggregate op);

    void visit(PostgresSimilarTo op);

    void visit(PostgresCollate op);

    void visit(PostgresPOSIXRegularExpression op);

    void visit(PostgresFromTable from);

    void visit(PostgresSubquery subquery);

    void visit(PostgresBinaryLogicalOperation op);

    void visit(PostgresLikeOperation op);

    default void visit(PostgresExpression expression) {
        if (expression instanceof PostgresConstant) {
            visit((PostgresConstant) expression);
        } else if (expression instanceof PostgresPostfixOperation) {
            visit((PostgresPostfixOperation) expression);
        } else if (expression instanceof PostgresColumnValue) {
            visit((PostgresColumnValue) expression);
        } else if (expression instanceof PostgresPrefixOperation) {
            visit((PostgresPrefixOperation) expression);
        } else if (expression instanceof PostgresSelect) {
            visit((PostgresSelect) expression);
        } else if (expression instanceof PostgresOrderByTerm) {
            visit((PostgresOrderByTerm) expression);
        } else if (expression instanceof PostgresFunction) {
            visit((PostgresFunction) expression);
        } else if (expression instanceof PostgresCastOperation) {
            visit((PostgresCastOperation) expression);
        } else if (expression instanceof PostgresBetweenOperation) {
            visit((PostgresBetweenOperation) expression);
        } else if (expression instanceof PostgresInOperation) {
            visit((PostgresInOperation) expression);
        } else if (expression instanceof PostgresAggregate) {
            visit((PostgresAggregate) expression);
        } else if (expression instanceof PostgresPostfixText) {
            visit((PostgresPostfixText) expression);
        } else if (expression instanceof PostgresSimilarTo) {
            visit((PostgresSimilarTo) expression);
        } else if (expression instanceof PostgresPOSIXRegularExpression) {
            visit((PostgresPOSIXRegularExpression) expression);
        } else if (expression instanceof PostgresCollate) {
            visit((PostgresCollate) expression);
        } else if (expression instanceof PostgresFromTable) {
            visit((PostgresFromTable) expression);
        } else if (expression instanceof PostgresSubquery) {
            visit((PostgresSubquery) expression);
        } else if (expression instanceof PostgresLikeOperation) {
            visit((PostgresLikeOperation) expression);
        } else if (expression instanceof PostgresColumnReference) {
            visit((PostgresColumnReference) expression);
        } else if (expression instanceof PostgresTableReference) {
            visit((PostgresTableReference) expression);
        } else {
            throw new AssertionError(expression);
        }
    }

    static String asString(PostgresExpression expr) {
        PostgresToStringVisitor visitor = new PostgresToStringVisitor();
        visitor.visit(expr);
        return visitor.get();
    }

    static String asExpectedValues(PostgresExpression expr) {
        PostgresExpectedValueVisitor v = new PostgresExpectedValueVisitor();
        v.visit(expr);
        return v.get();
    }

    static String getExpressionAsString(PostgresGlobalState globalState, PostgresDataType type,
            List<PostgresColumn> columns) {
        PostgresExpression expression = PostgresExpressionGenerator.generateExpression(globalState, columns, type);
        return asString(expression);
    }

}
