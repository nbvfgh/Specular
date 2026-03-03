package specular.postgres.ast;
import specular.postgres.PostgresSchema.PostgresDataType;
import specular.postgres.PostgresSchema;
import specular.postgres.gen.spatial.PostgresExpressionGeneratorWithSpatial;

import java.util.ArrayList;
import java.util.List;
public enum PostgresGeomTopoFunction {

    // https://postgis.net/docs/manual-dev/ST_Contains.html
    // ST_Contains(A, B) ⇔ (A ⋂ B = B) ∧ (Int(A) ⋂ Int(B) ≠ ∅)
    ST_CONTAINS("ST_CONTAINS", PostgresDataType.BOOLEAN, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    ST_ContainsProperly("ST_ContainsProperly", PostgresDataType.BOOLEAN, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    // https://postgis.net/docs/manual-dev/ST_Crosses.html
    // ST_Crosses(A, B) ⇔ (dim( Int(A) ⋂ Int(B) ) < max( dim( Int(A) ), dim( Int(B) ) )) ∧ (A ⋂ B ≠ A) ∧ (A ⋂ B ≠ B)
    ST_CROSSES("ST_CROSSES", PostgresDataType.BOOLEAN, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    // https://postgis.net/docs/manual-dev/ST_Disjoint.html
    // ST_Disjoint（A， B） ⇔ A ⋂ B = ∅
    ST_DISJOINT("ST_DISJOINT", PostgresDataType.BOOLEAN, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    // https://postgis.net/docs/manual-dev/ST_Equals.html Returns true if the given geometries are "topologically equal"
    // ST_Equals（A， B） ⇔ A = B ⇔ ST_Within（A，B） ∧ ST_Within（B，A）
    ST_EQUALS("ST_EQUALS", PostgresDataType.BOOLEAN, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    // https://postgis.net/docs/manual-dev/ST_Intersects.html
    // ST_Intersects（A， B） ⇔ A ⋂ B ≠ ∅
    ST_INTERSECTS("ST_INTERSECTS", PostgresDataType.BOOLEAN, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    // https://postgis.net/docs/manual-dev/ST_OrderingEquals.html
    // Returns t (TRUE) if the geometries are equal and the coordinates are in the same order
    ST_ORDERING_EQUALS("ST_ORDERINGEQUALS", PostgresDataType.BOOLEAN, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    // https://postgis.net/docs/manual-dev/ST_Overlaps.html
    // ST_Overlaps(A, B) ⇔ ( dim(A) = dim(B) = dim( Int(A) ⋂ Int(B) )) ∧ (A ⋂ B ≠ A) ∧ (A ⋂ B ≠ B)
    ST_OVERLAPS("ST_OVERLAPS", PostgresDataType.BOOLEAN, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    // https://postgis.net/docs/manual-dev/ST_Touches.html
    // ST_Touches（A， B） ⇔ （Int（A） ⋂ Int（B） = ∅） ∧ （A ⋂ B ≠ ∅）
    ST_TOUCHES("ST_TOUCHES", PostgresDataType.BOOLEAN, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    // https://postgis.net/docs/manual-dev/ST_Within.html
    // ST_Within(A, B) ⇔ (A ⋂ B = A) ∧ (Int(A) ⋂ Int(B) ≠ ∅)
    ST_WITHIN("ST_WITHIN", PostgresDataType.BOOLEAN, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    // https://postgis.net/docs/manual-dev/ST_CoveredBy.html
    //  ST_CoveredBy(A, B) ⇔ A ⋂ B = A
    ST_COVERED_BY("ST_COVEREDBY", PostgresDataType.BOOLEAN, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    // https://postgis.net/docs/manual-dev/ST_Covers.html
    // ST_Covers（A， B） ⇔ A ⋂ B = B
    ST_COVERS("ST_COVERS", PostgresDataType.BOOLEAN, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    // https://postgis.net/docs/manual-dev/ST_DWithin.html
    // Returns true if the geometries are within a given distance
    ST_DISTANCE_WITHIN("ST_DWITHIN", PostgresDataType.BOOLEAN, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY, PostgresDataType.FLOAT),

    ST_DISTANCE_FULLY_WITHIN("ST_DFULLYWITHIN", PostgresDataType.BOOLEAN, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY, PostgresDataType.FLOAT);

    private final String functionName;
    private final PostgresSchema.PostgresDataType returnType;
    private final PostgresSchema.PostgresDataType[] argTypes;
    PostgresGeomTopoFunction(String functionName, PostgresDataType returnType, PostgresDataType... indexType) {
        this.functionName = functionName;
        this.returnType = returnType;
        this.argTypes = indexType.clone();
    }

    public boolean isCompatibleWithReturnType(PostgresDataType t) {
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

    public static List<PostgresGeomTopoFunction> getSupportedFunctions(PostgresDataType type) {
        List<PostgresGeomTopoFunction> functions = new ArrayList<>();
        for (PostgresGeomTopoFunction func : values()) {
            if (func.isCompatibleWithReturnType(type)) {
                functions.add(func);
            }
        }
        return functions;
    }
}
