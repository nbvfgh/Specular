package specular.postgres.ast;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import specular.Randomly;
import specular.common.ast.FunctionNode;
import specular.postgres.PostgresSchema.PostgresDataType;
import specular.postgres.ast.PostgresAggregate.PostgresAggregateFunction;

/**
 * @see <a href="https://www.sqlite.org/lang_aggfunc.html">Built-in Aggregate Functions</a>
 */
public class PostgresAggregate extends FunctionNode<PostgresAggregateFunction, PostgresExpression>
        implements PostgresExpression {

    public enum PostgresAggregateFunction {
        AVG(PostgresDataType.INT),
//        BIT_AND(PostgresDataType.INT), BIT_OR(PostgresDataType.INT),
        BOOL_AND(PostgresDataType.BOOLEAN),
        BOOL_OR(PostgresDataType.BOOLEAN), COUNT(PostgresDataType.INT), EVERY(PostgresDataType.BOOLEAN), MAX, MIN,
        // STRING_AGG
        SUM(PostgresDataType.INT);

        private final PostgresDataType[] supportedReturnTypes;

        PostgresAggregateFunction(PostgresDataType... supportedReturnTypes) {
            this.supportedReturnTypes = supportedReturnTypes.clone();
        }

        public List<PostgresDataType> getTypes(PostgresDataType returnType) {
            return Arrays.asList(returnType);
        }

        public boolean supportsReturnType(PostgresDataType returnType) {
            return Arrays.stream(supportedReturnTypes).anyMatch(t -> t == returnType)
                    || supportedReturnTypes.length == 0;
        }

        public static List<PostgresAggregateFunction> getAggregates(PostgresDataType type) {
            return Arrays.stream(values()).filter(p -> p.supportsReturnType(type))
                    .collect(Collectors.toList());
        }

        public PostgresDataType getRandomReturnType() {
            if (supportedReturnTypes.length == 0) {
                return Randomly.fromOptions(PostgresDataType.getRandomTypeExceptGeom());
            } else {
                return Randomly.fromOptions(supportedReturnTypes);
            }
        }

    }

    public PostgresAggregate(List<PostgresExpression> args, PostgresAggregateFunction func) {
        super(func, args);
    }

}
