package specular.common.oracle;

import specular.GlobalState;
import specular.Randomly;
import specular.DBConnection;
import specular.common.query.ExpectedErrors;
import specular.common.query.Query;
import specular.common.query.SQLResultSet;
import specular.common.schema.AbstractRowValue;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

public abstract class SPEQROracleBase<S extends GlobalState<?, ?, C>, R extends AbstractRowValue<?, ?, ?>, E, C extends DBConnection>
        implements TestOracle<S> {
    public static final AtomicLong queryTime = new AtomicLong();

    protected final ExpectedErrors errors = new ExpectedErrors();


    public enum MutationType {
        EQUIVALENT, NECESSARY
    }

    /**
     * The generalization of a pivot row, as explained in the "Checking arbitrary expressions" paragraph of the PQS
     * paper.
     */
    protected E expression;
    protected final S globalState;

    protected SPEQROracleBase(S globalState) {
        this.globalState = globalState;
    }

    @Override
    public final void check() throws Exception {
        MutationType mutationType = Randomly.fromOptions(MutationType.values());
        List<Query<C>> queries = getPairQuery(mutationType);
        queries.forEach(query -> {
            globalState.getManager().incrementSelectQueryCount();
            globalState.getManager().incrementSelectQueryCount();
            try (SQLResultSet result = query.executeAndGet(globalState)){
            } catch (Exception e) {
                System.out.println(e.getMessage());
            }
            if (globalState.getOptions().logEachSelect()) {
                globalState.getLogger().writeCurrent(query.getQueryString());
            }
            globalState.getState().getLocalState().log(query.getQueryString());
        });
//        boolean isExpected = containsRows(isContainedQuery);
//        if (!isExpected) {
//            reportInconsistency(queries);
//        }
    }

    protected abstract boolean checkIsEquivalent() throws Exception;

    protected void reportInconsistency(List<Query<?>> query) {

        StringBuilder sb = new StringBuilder();
//        if (!rectifiedPredicates.isEmpty()) {
//            for (E rectifiedPredicate : rectifiedPredicates) {
//                sb.append("--");
//                sb.append(getExpectedValues(rectifiedPredicate).replace("\n", "\n-- "));
//            }
//            sb.append("\n");
//        }

        globalState.getState().getLocalState().log(sb.toString());
        throw new AssertionError(query);
    }

    protected abstract List<Query<C>> getPairQuery(MutationType mutationType) throws Exception;


}
