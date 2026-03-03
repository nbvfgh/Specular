package specular.postgres.oracle;

import specular.Randomly;
import specular.common.oracle.TestOracle;
import specular.common.query.SQLQueryAdapter;
import specular.postgres.PostgresGlobalState;
import specular.postgres.PostgresVisitor;
import specular.postgres.gen.PostgresRandomQueryGenerator;

public class PostgresFuzzer implements TestOracle<PostgresGlobalState> {

    private final PostgresGlobalState globalState;

    public PostgresFuzzer(PostgresGlobalState globalState) {
        this.globalState = globalState;
    }

    @Override
    public void check() throws Exception {
        String s = PostgresVisitor.asString(
                PostgresRandomQueryGenerator.createRandomQuery(Randomly.smallNumber() + 1, globalState)) + ';';
        try {
            globalState.executeStatement(new SQLQueryAdapter(s));
            globalState.getManager().incrementSelectQueryCount();
        } catch (Error e) {

        }
    }

}
