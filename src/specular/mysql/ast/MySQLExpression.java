package specular.mysql.ast;

import specular.common.ast.newast.Expression;

public interface MySQLExpression extends Expression {

    default MySQLConstant getExpectedValue() {
        throw new AssertionError("PQS not supported for this operator");
    }

}
