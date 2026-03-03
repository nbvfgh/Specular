package specular.postgres.ast;

import specular.common.ast.newast.Expression;
import specular.postgres.PostgresSchema.PostgresDataType;

public interface PostgresExpression extends Expression {

    default PostgresDataType getExpressionType() {
        return null;
    }

    default PostgresConstant getExpectedValue() {
        return null;
    }
}
