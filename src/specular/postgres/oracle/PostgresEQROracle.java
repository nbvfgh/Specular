package specular.postgres.oracle;

import specular.SQLConnection;
import specular.common.oracle.SPEQROracleBase;
import specular.common.query.Query;
import specular.common.query.SQLQueryAdapter;
import specular.postgres.PostgresGlobalState;
import specular.postgres.PostgresSchema;
import specular.postgres.PostgresVisitor;
import specular.postgres.ast.PostgresExpression;
import specular.postgres.ast.PostgresSelect;
import specular.postgres.gen.PostgresCommon;
import specular.postgres.gen.spatial.PostgresExpressionGeneratorWithSpatial;
import java.util.*;

public class PostgresEQROracle
    extends SPEQROracleBase<PostgresGlobalState, PostgresSchema.PostgresRowValue, PostgresExpression, SQLConnection> {
    private List<PostgresSchema.PostgresColumn> fetchColumns;
    private PostgresExpressionGeneratorWithSpatial gen;


    public PostgresEQROracle(PostgresGlobalState globalState) {
        super(globalState);
        PostgresCommon.addCommonExpressionErrors(errors);
        PostgresCommon.addCommonFetchErrors(errors);
    }

    @Override
    protected boolean checkIsEquivalent() {
        return true;
    }

    @Override
    protected List<Query<SQLConnection>> getPairQuery(MutationType mutationType) {
        List<Query<SQLConnection>> queries = new ArrayList<>();
        PostgresSchema.PostgresTables targetTables = globalState.getSchema().getRandomTableNonEmptyTables();
        gen = new PostgresExpressionGeneratorWithSpatial(globalState).setTablesAndColumns(targetTables);

        List<PostgresExpression> fetchColumns = gen.generateFetchColumns(false);
        PostgresSelect selectStatement = new PostgresSelect();
        selectStatement.setFetchColumns(fetchColumns.get(0));
        selectStatement.setFromList(gen.getTableRefs());
//        selectStatement.setJoinClauses(gen.getRandomJoinClauses());
        queries.add(new SQLQueryAdapter(PostgresVisitor.asString(selectStatement)));

        for(int i = 1; i < fetchColumns.size(); i++){
            PostgresSelect equalSelect = new PostgresSelect();
            equalSelect.setFetchColumns(fetchColumns.get(i));
            equalSelect.setFromList(selectStatement.getFromList());
            equalSelect.setJoinClauses(selectStatement.getJoinClauses());
            queries.add(new SQLQueryAdapter(PostgresVisitor.asString(equalSelect)));
        }

        return queries;
    }




}