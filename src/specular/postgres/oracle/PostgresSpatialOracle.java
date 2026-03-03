package specular.postgres.oracle;

import specular.Randomly;
import specular.SQLConnection;
import specular.common.oracle.SPOracleBase;
import specular.common.query.Query;
import specular.common.query.SQLQueryAdapter;
import specular.postgres.PostgresGlobalState;
import specular.postgres.PostgresSchema;
import specular.postgres.PostgresVisitor;
import specular.postgres.ast.*;
import specular.postgres.gen.PostgresCommon;
import specular.postgres.gen.PostgresExpressionGenerator;

import java.sql.SQLException;
import java.util.List;
import java.util.stream.Collectors;

public class PostgresSpatialOracle
        extends SPOracleBase<PostgresGlobalState, PostgresSchema.PostgresRowValue, PostgresExpression, SQLConnection> {
    private List<PostgresSchema.PostgresColumn> fetchColumns;
    public PostgresSpatialOracle(PostgresGlobalState globalState) {
        super(globalState);
        PostgresCommon.addCommonExpressionErrors(errors);
        PostgresCommon.addCommonFetchErrors(errors);
    }

    @Override
    protected Query<SQLConnection> getKnownResultQuery() throws Exception {
        PostgresSchema.PostgresTables randomFromTables = globalState.getSchema().getRandomTableNonEmptyTables();

        PostgresSelect selectStatement = new PostgresSelect();
        selectStatement.setSelectType(Randomly.fromOptions(PostgresSelect.SelectType.values()));
        List<PostgresSchema.PostgresColumn> columns = randomFromTables.getColumns()
                .stream().filter(c -> c.getType()== PostgresSchema.PostgresDataType.GEOMETRY).collect(Collectors.toList());

        // TODO:
        expectedRowValue = randomFromTables.getRandomRowValue(globalState.getConnection());
        fetchColumns = columns;
        selectStatement.setFromList(randomFromTables.getTables().stream().map(t -> new PostgresSelect.PostgresFromTable(t, false))
                .collect(Collectors.toList()));

        selectStatement.setFetchColumns(fetchColumns.stream()
                .map(c -> new PostgresColumnValue(getFetchValueAliasedColumn(c), expectedRowValue.getValues().get(c)))
                .collect(Collectors.toList()));

        PostgresExpression whereClause = generateRectifiedExpression(columns, null);
        selectStatement.setWhereClause(whereClause);

        List<PostgresExpression> orderBy = new PostgresExpressionGenerator(globalState).setColumns(columns)
                .generateOrderBys();
        selectStatement.setOrderByClauses(orderBy);
        return new SQLQueryAdapter(PostgresVisitor.asString(selectStatement));
    }

    /*
     * Prevent name collisions by aliasing the column.
     */
    private PostgresSchema.PostgresColumn getFetchValueAliasedColumn(PostgresSchema.PostgresColumn c) {
        PostgresSchema.PostgresColumn aliasedColumn = new PostgresSchema.PostgresColumn(c.getName() + " AS " + c.getTable().getName() + c.getName(),
                c.getType());
        aliasedColumn.setTable(c.getTable());
        return aliasedColumn;
    }

    private PostgresExpression generateRectifiedExpression(List<PostgresSchema.PostgresColumn> columns, PostgresSchema.PostgresRowValue rw) {
        PostgresExpression expr = new PostgresExpressionGenerator(globalState).setColumns(columns).setRowValue(rw)
                .generateExpressionWithExpectedResult(PostgresSchema.PostgresDataType.BOOLEAN);
        PostgresExpression result;
        if (expr.getExpectedValue().isNull()) {
            result = PostgresPostfixOperation.create(expr, PostgresPostfixOperation.PostfixOperator.IS_NULL);
        } else {
            result = PostgresPostfixOperation.create(expr,
                    expr.getExpectedValue().cast(PostgresSchema.PostgresDataType.BOOLEAN).asBoolean() ? PostgresPostfixOperation.PostfixOperator.IS_TRUE
                            : PostgresPostfixOperation.PostfixOperator.IS_FALSE);
        }
        rectifiedPredicates.add(result);
        return result;
    }

    @Override
    protected Query<SQLConnection> getContainmentCheckQuery(Query<?> query) throws SQLException {
        StringBuilder sb = new StringBuilder();
        sb.append("SELECT * FROM ("); // ANOTHER SELECT TO USE ORDER BY without restrictions
        sb.append(query.getUnterminatedQueryString());
        sb.append(") as result WHERE ");
        int i = 0;
        for (PostgresSchema.PostgresColumn c : fetchColumns) {
            if (i++ != 0) {
                sb.append(" AND ");
            }
            sb.append("result.");
            sb.append(c.getTable().getName());
            sb.append(c.getName());
            if (expectedRowValue.getValues().get(c).isNull()) {
                sb.append(" IS NULL");
            } else {
                sb.append(" = ");
                sb.append(expectedRowValue.getValues().get(c).getTextRepresentation());
            }
        }
        String resultingQueryString = sb.toString();
        return new SQLQueryAdapter(resultingQueryString, errors);
    }

    @Override
    protected String getExpectedValues(PostgresExpression expr) {
        return PostgresVisitor.asExpectedValues(expr);
    }
}
