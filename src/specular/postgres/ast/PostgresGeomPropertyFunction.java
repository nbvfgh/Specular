package specular.postgres.ast;


import specular.postgres.PostgresSchema.PostgresDataType;
import specular.postgres.PostgresSchema;
import specular.postgres.gen.spatial.PostgresExpressionGeneratorWithSpatial;

import java.util.ArrayList;
import java.util.List;

public enum PostgresGeomPropertyFunction {

    // https://postgis.net/docs/manual-dev/ST_Area.html
    ST_AREA("ST_AREA", PostgresDataType.FLOAT, PostgresDataType.GEOMETRY),

    // 0 for POINT, 1 for LINESTRING, 2 for POLYGON, and the largest dimension of the components of a GEOMETRYCOLLECTION.
    ST_DIMENSION("ST_DIMENSION", PostgresDataType.INT, PostgresDataType.GEOMETRY),

    ST_IS_VALID("ST_ISVALID", PostgresDataType.BOOLEAN, PostgresDataType.GEOMETRY),

    ST_LENGTH("ST_LENGTH", PostgresDataType.FLOAT, PostgresDataType.GEOMETRY),


    ST_DISTANCE("ST_DISTANCE", PostgresDataType.FLOAT, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    ST_MAX_DISTANCE("ST_MAXDISTANCE", PostgresDataType.FLOAT, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY);

    private final String functionName;
    private final PostgresSchema.PostgresDataType returnType;
    private final PostgresSchema.PostgresDataType[] argTypes;
    PostgresGeomPropertyFunction(String functionName, PostgresSchema.PostgresDataType returnType, PostgresSchema.PostgresDataType... indexType) {
        this.functionName = functionName;
        this.returnType = returnType;
        this.argTypes = indexType.clone();
    }

    public boolean isCompatibleWithReturnType(PostgresSchema.PostgresDataType t) {
        return t == returnType;
    }

    public PostgresExpression[] getArguments(PostgresExpressionGeneratorWithSpatial gen, int depth) {
        PostgresExpression[] args = new PostgresExpression[argTypes.length];
        for (int i = 0; i < args.length; i++) {
            args[i] = gen.generateExpression(depth, argTypes[i]);
        }
        return args;
    }

    public String getName() {
        return functionName;
    }

    public static List<PostgresGeomPropertyFunction> getSupportedFunctions(PostgresSchema.PostgresDataType type) {
        List<PostgresGeomPropertyFunction> functions = new ArrayList<>();
        for (PostgresGeomPropertyFunction func : values()) {
            if (func.isCompatibleWithReturnType(type)) {
                functions.add(func);
            }
        }
        return functions;
    }
}
