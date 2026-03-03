package specular.postgres.ast;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import specular.common.ast.FunctionNode;
import specular.postgres.PostgresSchema.PostgresDataType;
import specular.postgres.ast.PostgresSpatialAggregate.PostgresSpatialAggregateFunction;

/**
 * @see <a href="https://www.sqlite.org/lang_aggfunc.html">Built-in Aggregate Functions</a>
 */
public class PostgresSpatialAggregate extends FunctionNode<PostgresSpatialAggregateFunction, PostgresExpression>
        implements PostgresExpression {

    public PostgresSpatialAggregate(List<PostgresExpression> args, PostgresSpatialAggregate.PostgresSpatialAggregateFunction func) {
        super(func, args);
    }

    public enum PostgresSpatialAggregateFunction {
        ST_UNION(PostgresDataType.GEOMETRY),
        ST_COLLECT(PostgresDataType.GEOMETRY),
        ST_EXTENT(PostgresDataType.GEOMETRY),
        ST_MEM_UNION(PostgresDataType.GEOMETRY);

        private final PostgresDataType[] args;

        PostgresSpatialAggregateFunction(PostgresDataType... args) {
            this.args = args.clone();
        }

        public List<PostgresDataType> getTypes(PostgresDataType returnType) {
            return Collections.singletonList(returnType);
        }

        public boolean supportsReturnType(PostgresDataType returnType) {
            return Arrays.stream(args).anyMatch(t -> t == returnType)
                    || args.length == 0;
        }

        public static List<PostgresSpatialAggregateFunction> getAggregates(PostgresDataType type) {
            return Arrays.stream(values()).filter(p -> p.supportsReturnType(type))
                    .collect(Collectors.toList());

        }
    }

}
