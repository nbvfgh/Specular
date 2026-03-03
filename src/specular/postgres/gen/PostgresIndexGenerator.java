package specular.postgres.gen;

import java.util.List;

import specular.Randomly;
import specular.common.DBMSCommon;
import specular.common.query.ExpectedErrors;
import specular.common.query.SQLQueryAdapter;
import specular.postgres.PostgresGlobalState;
import specular.postgres.PostgresSchema.PostgresIndex;
import specular.postgres.PostgresSchema.PostgresTable;

public final class PostgresIndexGenerator {

    private PostgresIndexGenerator() {
    }

    public enum IndexType {
        GIST, SPGIST
    }

    public static SQLQueryAdapter generate(PostgresGlobalState globalState) {
        ExpectedErrors errors = new ExpectedErrors();
        StringBuilder sb = new StringBuilder();
        sb.append("CREATE");
//        if (Randomly.getBoolean()) {
//            sb.append(" UNIQUE");
//        }
        sb.append(" INDEX ");
        /*
         * Commented out as a workaround for https://www.postgresql.org/message-id/CA%2Bu7OA4XYhc-
         * qyCgJqwwgMGZDWAyeH821oa5oMzm_HEifZ4BeA%40mail.gmail.com
         */
        // if (Randomly.getBoolean()) {
        // sb.append("CONCURRENTLY ");
        // }
        PostgresTable randomTable = globalState.getSchema().getRandomTable(t -> !t.isView()); // TODO: materialized
        // views
        String indexName = getNewIndexName(randomTable);
        sb.append(indexName);
        sb.append(" ON ");
        if (Randomly.getBoolean()) {
            sb.append("ONLY ");
        }
        sb.append(randomTable.getName());
        IndexType method;
        sb.append(" USING ");
        method = Randomly.fromOptions(IndexType.values());
        sb.append(method);
        sb.append("(");
        sb.append(randomTable.getRandomColumn().getName());
        // if (Randomly.getBoolean()) {
        // sb.append(" ");
        // sb.append("COLLATE ");
        // sb.append(Randomly.fromOptions("C", "POSIX"));
        // }
//                if (Randomly.getBooleanWithRatherLowProbability()) {
//                    sb.append(" ");
//                    sb.append(globalState.getRandomOpclass());
//                    errors.add("does not accept");
//                    errors.add("does not exist for access method");
//                }
//                if (Randomly.getBoolean()) {
//                    sb.append(" ");
//                    sb.append(Randomly.fromOptions("ASC", "DESC"));
//                }
//                if (Randomly.getBooleanWithRatherLowProbability()) {
//                    sb.append(" NULLS ");
//                    sb.append(Randomly.fromOptions("FIRST", "LAST"));
//                }
        sb.append(")");

        return new SQLQueryAdapter(sb.toString(), errors);
    }

    private static String getNewIndexName(PostgresTable randomTable) {
        List<PostgresIndex> indexes = randomTable.getIndexes();
        int indexI = 0;
        while (true) {
            String indexName = DBMSCommon.createIndexName(indexI++);
            if (indexes.stream().noneMatch(i -> i.getIndexName().equals(indexName))) {
                return indexName;
            }
        }
    }

}
