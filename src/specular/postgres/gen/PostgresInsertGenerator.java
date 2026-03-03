package specular.postgres.gen;

import specular.Randomly;
import specular.common.gen.GeometryGenerator;
import specular.common.query.SQLQueryAdapter;
import specular.common.schema.AbstractTableColumn;
import specular.postgres.PostgresGlobalState;
import specular.postgres.PostgresSchema;
import specular.postgres.PostgresSchema.PostgresColumn;
import specular.postgres.PostgresSchema.PostgresTable;
import specular.postgres.PostgresVisitor;
import specular.postgres.ast.PostgresConstant;
import specular.postgres.ast.PostgresExpression;
import specular.postgres.gen.spatial.PostgresExpressionGeneratorWithSpatial;

import java.util.List;
import java.util.stream.Collectors;


public final class PostgresInsertGenerator {
    private static GeometryGenerator geometryGenerator = new GeometryGenerator();
    private PostgresInsertGenerator() {
    }

    public static SQLQueryAdapter insert(PostgresGlobalState globalState) {
        PostgresTable table = globalState.getSchema().getRandomTable(PostgresTable::isInsertable);
//        ExpectedErrors errors = new ExpectedErrors();
//        errors.add("cannot insert into column");
//        PostgresCommon.addCommonExpressionErrors(errors);
//        PostgresCommon.addCommonInsertUpdateErrors(errors);
//        PostgresCommon.addCommonExpressionErrors(errors);
//        errors.add("multiple assignments to same column");
//        errors.add("violates foreign key constraint");
//        errors.add("value too long for type character varying");
//        errors.add("conflicting key value violates exclusion constraint");
//        errors.add("violates not-null constraint");
//        errors.add("current transaction is aborted");
//        errors.add("bit string too long");
//        errors.add("new row violates check option for view");
//        errors.add("reached maximum value of sequence");
//        errors.add("but expression is of type");
        StringBuilder sb = new StringBuilder();
        sb.append("INSERT INTO ");
        sb.append(table.getName());
        List<PostgresColumn> columns = table.getRandomNonEmptyColumnSubset();
        sb.append("(");
        sb.append(columns.stream().map(AbstractTableColumn::getName).collect(Collectors.joining(", ")));
        sb.append(")");
//        if (Randomly.getBooleanWithRatherLowProbability()) {
//            sb.append(" OVERRIDING");
//            sb.append(" ");
//            sb.append(Randomly.fromOptions("SYSTEM", "USER"));
//            sb.append(" VALUE");
//        }
        sb.append(" VALUES");

        int n = Randomly.smallNumber() + 1;
        for (int i = 0; i < n; i++) {
            if (i != 0) {
                sb.append(", ");
            }
            insertRow(globalState, sb, columns);
        }

//        errors.add("duplicate key value violates unique constraint");
//        errors.add("identity column defined as GENERATED ALWAYS");
//        errors.add("out of range");
//        errors.add("violates check constraint");
//        errors.add("no partition of relation");
//        errors.add("invalid input syntax");
//        errors.add("division by zero");
//        errors.add("violates foreign key constraint");
//        errors.add("data type unknown");
        return new SQLQueryAdapter(sb.toString(), null);
    }

    private static void insertRow(PostgresGlobalState globalState, StringBuilder sb, List<PostgresColumn> columns) {
        sb.append("(");
        for (int i = 0; i < columns.size(); i++) {
            if (i != 0) {
                sb.append(", ");
            }
            PostgresExpression generateConstant;
            if(columns.get(i).getType() == PostgresSchema.PostgresDataType.GEOMETRY) {
                //                geomConstant.topologicalPreserveMutate();
                generateConstant = new PostgresConstant.GeomConstant(geometryGenerator.generateRandomGeometry());
            }else {
                if (Randomly.getBoolean()) {
                    generateConstant = PostgresExpressionGeneratorWithSpatial.generateConstant(globalState.getRandomly(),
                            columns.get(i).getType());
                } else {
                    generateConstant = new PostgresExpressionGeneratorWithSpatial(globalState)
                            .generateExpression(columns.get(i).getType());
                }
            }
            sb.append(PostgresVisitor.asString(generateConstant));

        }
        sb.append(")");
    }

}
