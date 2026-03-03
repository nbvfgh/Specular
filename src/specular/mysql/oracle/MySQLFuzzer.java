package specular.mysql.oracle;

import specular.Randomly;
import specular.common.oracle.TestOracle;
import specular.common.query.SQLQueryAdapter;
import specular.mysql.MySQLGlobalState;
import specular.mysql.MySQLVisitor;
import specular.mysql.gen.MySQLRandomQuerySynthesizer;

public class MySQLFuzzer implements TestOracle<MySQLGlobalState> {

    private final MySQLGlobalState globalState;

    public MySQLFuzzer(MySQLGlobalState globalState) {
        this.globalState = globalState;
    }

    @Override
    public void check() throws Exception {
        String s = MySQLVisitor.asString(MySQLRandomQuerySynthesizer.generate(globalState, Randomly.smallNumber() + 1))
                + ';';
        try {
            globalState.executeStatement(new SQLQueryAdapter(s));
            globalState.getManager().incrementSelectQueryCount();
        } catch (Error e) {

        }
    }

}
