package specular.mariadb.oracle;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import specular.ComparatorHelper;
import specular.Randomly;
import specular.common.oracle.TestOracle;
import specular.common.query.ExpectedErrors;
import specular.common.query.SQLQueryAdapter;
import specular.mariadb.MariaDBErrors;
import specular.mariadb.MariaDBProvider.MariaDBGlobalState;
import specular.mariadb.MariaDBSchema;
import specular.mariadb.MariaDBSchema.MariaDBTables;
import specular.mariadb.ast.MariaDBColumnName;
import specular.mariadb.ast.MariaDBExpression;
import specular.mariadb.ast.MariaDBJoin;
import specular.mariadb.ast.MariaDBSelectStatement;
import specular.mariadb.ast.MariaDBTableReference;
import specular.mariadb.ast.MariaDBVisitor;
import specular.mariadb.gen.MariaDBExpressionGenerator;
import specular.mariadb.gen.MariaDBSetGenerator;

public class MariaDBDQPOracle implements TestOracle<MariaDBGlobalState> {
    private final MariaDBGlobalState state;
    private final MariaDBSchema s;
    private MariaDBExpressionGenerator gen;
    private MariaDBSelectStatement select;
    private final ExpectedErrors errors = new ExpectedErrors();

    public MariaDBDQPOracle(MariaDBGlobalState globalState) {
        state = globalState;
        s = globalState.getSchema();
        MariaDBErrors.addCommonErrors(errors);
    }

    @Override
    public void check() throws Exception {
        MariaDBTables tables = s.getRandomTableNonEmptyTables();
        gen = new MariaDBExpressionGenerator(state.getRandomly()).setColumns(tables.getColumns());

        List<MariaDBExpression> fetchColumns = new ArrayList<>();
        fetchColumns.addAll(Randomly.nonEmptySubset(tables.getColumns()).stream().map(c -> new MariaDBColumnName(c))
                .collect(Collectors.toList()));

        select = new MariaDBSelectStatement();
        select.setFetchColumns(fetchColumns);

        select.setSelectType(Randomly.fromOptions(MariaDBSelectStatement.MariaDBSelectType.values()));
        if (Randomly.getBoolean()) {
            select.setWhereClause(gen.getRandomExpression());
        }
        if (Randomly.getBoolean()) {
            select.setGroupByClause(fetchColumns);
        }

        // Set the join.
        List<MariaDBJoin> joinExpressions = MariaDBJoin.getRandomJoinClauses(tables.getTables(), state.getRandomly());
        select.setJoinClauses(joinExpressions);

        // Set the from clause from the tables that are not used in the join.
        select.setFromList(
                tables.getTables().stream().map(t -> new MariaDBTableReference(t)).collect(Collectors.toList()));

        // Get the result of the first query
        String originalQueryString = MariaDBVisitor.asString(select);
        List<String> originalResult = ComparatorHelper.getResultSetFirstColumnAsString(originalQueryString, errors,
                state);

        List<SQLQueryAdapter> optimizationList = MariaDBSetGenerator.getAllOptimizer(state);
        for (SQLQueryAdapter optimization : optimizationList) {
            optimization.execute(state);
            List<String> result = ComparatorHelper.getResultSetFirstColumnAsString(originalQueryString, errors, state);
            try {
                ComparatorHelper.assumeResultSetsAreEqual(originalResult, result, originalQueryString,
                        List.of(originalQueryString), state);
            } catch (AssertionError e) {
                String assertionMessage = String.format(
                        "The size of the result sets mismatch (%d and %d)!" + System.lineSeparator()
                                + "First query: \"%s\", whose cardinality is: %d" + System.lineSeparator()
                                + "Second query:\"%s\", whose cardinality is: %d",
                        originalResult.size(), result.size(), originalQueryString, originalResult.size(),
                        String.join(";", originalQueryString), result.size());
                assertionMessage += System.lineSeparator() + "The setting: " + optimization.getQueryString();
                throw new AssertionError(assertionMessage);
            }
        }

    }

}
