package specular.common.oracle;

import java.util.ArrayList;
import java.util.List;

import specular.GlobalState;
import specular.IgnoreMeException;
import specular.DBConnection;
import specular.common.query.ExpectedErrors;
import specular.common.query.Query;
import specular.common.query.SQLResultSet;
import specular.common.schema.AbstractRowValue;

public abstract class SPOracleBase<S extends GlobalState<?, ?, C>, R extends AbstractRowValue<?, ?, ?>, E, C extends DBConnection>
        implements TestOracle<S> {

    protected final ExpectedErrors errors = new ExpectedErrors();

    /**
     * The predicates used in WHERE and JOIN clauses, which yield TRUE for the pivot row.
     */
    protected final List<E> rectifiedPredicates = new ArrayList<>();

    /**
     * The generalization of a pivot row, as explained in the "Checking arbitrary expressions" paragraph of the PQS
     * paper.
     */
    protected E expression;
    protected final S globalState;
    protected R expectedRowValue;

    protected SPOracleBase(S globalState) {
        this.globalState = globalState;
    }

    @Override
    public final void check() throws Exception {
        rectifiedPredicates.clear();
        Query<C> knownResultQuery = getKnownResultQuery();
        if (globalState.getOptions().logEachSelect()) {
            globalState.getLogger().writeCurrent(knownResultQuery.getQueryString());
        }
        Query<C> isContainedQuery = getContainmentCheckQuery(knownResultQuery);
        if (globalState.getOptions().logEachSelect()) {
            globalState.getLogger().writeCurrent(isContainedQuery.getQueryString());
        }
        globalState.getState().getLocalState().log(isContainedQuery.getQueryString());
        boolean isExpected = containsRows(isContainedQuery);
        if (!isExpected) {
            reportInconsistency(knownResultQuery);
        }
    }

    /**
     * Checks whether the result set contains at least a single row.
     *
     * @param query
     *            the query for which to check whether its result set contains any rows
     *
     * @return true if at least one row is contained, false otherwise
     *
     * @throws Exception
     *             if the query unexpectedly fails
     */
    private boolean containsRows(Query<C> query) throws Exception {
        try (SQLResultSet result = query.executeAndGet(globalState)) {
            if (result == null) {
                throw new IgnoreMeException();
            }
            return !result.isClosed();
        }
    }

    protected void reportInconsistency(Query<?> query) {

        StringBuilder sb = new StringBuilder();
        if (!rectifiedPredicates.isEmpty()) {
            for (E rectifiedPredicate : rectifiedPredicates) {
                sb.append("--");
                sb.append(getExpectedValues(rectifiedPredicate).replace("\n", "\n-- "));
            }
            sb.append("\n");
        }

        globalState.getState().getLocalState().log(sb.toString());
        throw new AssertionError(query);
    }

    /**
     * Gets a query that checks whether the pivot row is contained in the result. If the pivot row is contained, the
     * query will fetch at least one row. If the pivot row is not contained, no rows will be fetched. This corresponds
     * to step 7 described in the PQS paper.
     *
     * @param pivotRowQuery
     *            the query that is guaranteed to fetch the pivot row, potentially among other rows
     *
     * @return a query that checks whether the pivot row is contained in pivotRowQuery
     *
     * @throws Exception
     *             if an unexpected error occurs
     */
    protected abstract Query<C> getContainmentCheckQuery(Query<?> pivotRowQuery) throws Exception;

    /**
     * Obtains a rectified query (i.e., a query that is guaranteed to fetch the pivot row. This corresponds to steps 2-5
     * of the PQS paper.
     *
     * @return the rectified query
     *
     * @throws Exception
     *             if an unexpected error occurs
     */
    protected abstract Query<C> getKnownResultQuery() throws Exception;

    /**
     * Prints the value to which the expression is expected to evaluate, and then recursively prints the subexpressions'
     * expected values.
     *
     * @param expr
     *            the expression whose expected value should be printed
     *
     * @return a string representing the expected value of the expression and its subexpressions
     */
    protected abstract String getExpectedValues(E expr);

}
