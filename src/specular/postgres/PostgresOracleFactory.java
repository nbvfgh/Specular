package specular.postgres;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import specular.OracleFactory;
import specular.common.oracle.CERTOracle;
import specular.common.oracle.CompositeTestOracle;
import specular.common.oracle.NoRECOracle;
import specular.common.oracle.TLPWhereOracle;
import specular.common.oracle.TestOracle;
import specular.common.query.ExpectedErrors;
import specular.common.query.SQLResultSet;
import specular.postgres.gen.PostgresCommon;
import specular.postgres.gen.PostgresExpressionGenerator;
import specular.postgres.oracle.PostgresFuzzer;
import specular.postgres.oracle.PostgresPivotedQuerySynthesisOracle;
import specular.postgres.oracle.PostgresEQROracle;
import specular.postgres.oracle.tlp.PostgresTLPAggregateOracle;
import specular.postgres.oracle.tlp.PostgresTLPHavingOracle;

public enum PostgresOracleFactory implements OracleFactory<PostgresGlobalState> {
    SPRD{
        @Override
        public TestOracle<PostgresGlobalState> create(PostgresGlobalState globalState) {
            return new PostgresEQROracle(globalState);
        }
    },
    NOREC {
        @Override
        public TestOracle<PostgresGlobalState> create(PostgresGlobalState globalState) throws SQLException {
            PostgresExpressionGenerator gen = new PostgresExpressionGenerator(globalState);
            ExpectedErrors errors = ExpectedErrors.newErrors().with(PostgresCommon.getCommonExpressionErrors())
                    .with(PostgresCommon.getCommonFetchErrors())
                    .withRegex(PostgresCommon.getCommonExpressionRegexErrors()).build();
            return new NoRECOracle<>(globalState, gen, errors);
        }
    },
    PQS {
        @Override
        public TestOracle<PostgresGlobalState> create(PostgresGlobalState globalState) throws SQLException {
            return new PostgresPivotedQuerySynthesisOracle(globalState);
        }

        @Override
        public boolean requiresAllTablesToContainRows() {
            return true;
        }
    },
    WHERE {
        @Override
        public TestOracle<PostgresGlobalState> create(PostgresGlobalState globalState) throws SQLException {
            PostgresExpressionGenerator gen = new PostgresExpressionGenerator(globalState);
            ExpectedErrors expectedErrors = ExpectedErrors.newErrors().with(PostgresCommon.getCommonExpressionErrors())
                    .with(PostgresCommon.getCommonFetchErrors())
                    .withRegex(PostgresCommon.getCommonExpressionRegexErrors()).build();

            return new TLPWhereOracle<>(globalState, gen, expectedErrors);
        }

    },
    HAVING {
        @Override
        public TestOracle<PostgresGlobalState> create(PostgresGlobalState globalState) throws SQLException {
            return new PostgresTLPHavingOracle(globalState);
        }

    },
    AGGREGATE{
        @Override
        public TestOracle<PostgresGlobalState> create(PostgresGlobalState globalState) throws SQLException {
            return new PostgresTLPAggregateOracle(globalState);
        }
    },
    QUERY_PARTITIONING {
        @Override
        public TestOracle<PostgresGlobalState> create(PostgresGlobalState globalState) throws Exception {
            List<TestOracle<PostgresGlobalState>> oracles = new ArrayList<>();
            oracles.add(WHERE.create(globalState));
//            oracles.add(HAVING.create(globalState));
//            oracles.add(AGGREGATE.create(globalState));
            return new CompositeTestOracle<>(oracles, globalState);
        }
    },
    CERT {
        @Override
        public TestOracle<PostgresGlobalState> create(PostgresGlobalState globalState) throws SQLException {
            PostgresExpressionGenerator gen = new PostgresExpressionGenerator(globalState);
            ExpectedErrors errors = ExpectedErrors.newErrors().with(PostgresCommon.getCommonExpressionErrors())
                    .withRegex(PostgresCommon.getCommonExpressionRegexErrors())
                    .with(PostgresCommon.getCommonFetchErrors()).with(PostgresCommon.getCommonInsertUpdateErrors())
                    .with(PostgresCommon.getGroupingErrors()).with(PostgresCommon.getCommonInsertUpdateErrors())
                    .with(PostgresCommon.getCommonRangeExpressionErrors()).build();
            CERTOracle.CheckedFunction<SQLResultSet, Optional<Long>> rowCountParser = (rs) -> {
                String content = rs.getString(1).trim();
                if (content.contains("Result") && content.contains("rows=")) {
                    try {
                        int ind = content.indexOf("rows=");
                        long number = Long.parseLong(content.substring(ind + 5).split(" ")[0]);
                        return Optional.of(number);
                    } catch (Exception e) {
                    }
                }
                return Optional.empty();
            };
            CERTOracle.CheckedFunction<SQLResultSet, Optional<String>> queryPlanParser = (rs) -> {
                String content = rs.getString(1).trim();
                String[] planPart = content.split("-> ");
                String plan = planPart[planPart.length - 1];
                return Optional.of(plan.split("  ")[0].trim());
            };
            return new CERTOracle<>(globalState, gen, errors, rowCountParser, queryPlanParser);
        }

        @Override
        public boolean requiresAllTablesToContainRows() {
            return true;
        }
    },
    FUZZER {
        @Override
        public TestOracle<PostgresGlobalState> create(PostgresGlobalState globalState) throws Exception {
            return new PostgresFuzzer(globalState);
        }

    };

}
