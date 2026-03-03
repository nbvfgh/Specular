package specular.postgres.ast;

import java.util.ArrayList;
import java.util.List;

import specular.postgres.PostgresSchema.PostgresDataType;
import specular.postgres.gen.PostgresExpressionGenerator;
import specular.postgres.gen.spatial.PostgresExpressionGeneratorWithSpatial;

public enum PostgresFunctionWithUnknownResult {


    // https://www.postgresql.org/docs/devel/functions-info.html#FUNCTIONS-INFO-SESSION-TABLE
    CURRENT_DATABASE("current_database", PostgresDataType.TEXT);// name

    private final String functionName;
    private final PostgresDataType returnType;
    private final PostgresDataType[] argTypes;

    PostgresFunctionWithUnknownResult(String functionName, PostgresDataType returnType, PostgresDataType... indexType) {
        this.functionName = functionName;
        this.returnType = returnType;
        this.argTypes = indexType.clone();

    }

    public boolean isCompatibleWithReturnType(PostgresDataType t) {
        return t == returnType;
    }


    public PostgresExpression[] getArguments(PostgresDataType returnType, PostgresExpressionGenerator gen, int depth) {
        PostgresExpression[] args = new PostgresExpression[argTypes.length];
        for (int i = 0; i < args.length; i++) {
            args[i] = gen.generateExpression(depth, argTypes[i]);
        }
        return args;

    }

    public PostgresExpression[] getArguments(PostgresDataType returnType, PostgresExpressionGeneratorWithSpatial gen, int depth) {
        PostgresExpression[] args = new PostgresExpression[argTypes.length];
        for (int i = 0; i < args.length; i++) {
            args[i] = gen.generateExpression(depth, argTypes[i]);
        }
        return args;

    }

    public String getName() {
        return functionName;
    }

    public static List<PostgresFunctionWithUnknownResult> getSupportedFunctions(PostgresDataType type) {
        List<PostgresFunctionWithUnknownResult> functions = new ArrayList<>();
        for (PostgresFunctionWithUnknownResult func : values()) {
            if (func.isCompatibleWithReturnType(type)) {
                functions.add(func);
            }
        }
        return functions;
    }

}
