package specular.postgres.ast;

import specular.postgres.PostgresSchema.PostgresDataType;
import specular.postgres.PostgresSchema;
import specular.postgres.gen.spatial.PostgresExpressionGeneratorWithSpatial;

import java.util.ArrayList;
import java.util.List;


public enum PostgresGeomConstructFunction {

    // overlap 函数

//    // https://postgis.net/docs/manual-dev/CG_3DUnion.html  collect
//    CG_3D_UNION_2INPUT_VARIANT("CG_3DUnion", PostgresDataType.GEOM , PostgresDataType.GEOM, PostgresDataType.GEOM),
//    CG_3D_UNION_AGGREGATE_VARIANT("CG_3DUnion", PostgresDataType.GEOM , PostgresDataType.GEOM),

    ST_GEOM_FROM_TEXT("ST_GEOMFROMTEXT", PostgresDataType.GEOMETRY, PostgresDataType.TEXT),

    // https://postgis.net/docs/manual-dev/ST_Collect.html A+B
    ST_COLLECT_2INPUT_VARIANT("ST_COLLECT", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),
    ST_COLLECT_AGGREGATE_VARIANT("ST_COLLECT", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    // https://postgis.net/docs/manual-dev/ST_Union.html A+B
    ST_UNION_2INPUT_VARIANT("ST_UNION", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),
    ST_UNION_AGGREGATE_VARIANT("ST_UNION", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    // https://postgis.net/docs/manual-dev/ST_UnaryUnion.html
    // used to fix MultiPolygons which are invalid due to overlapping components.
    ST_UNARY_UNION("ST_UNARYUNION", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),
    
    // https://postgis.net/docs/manual-dev/ST_MemUnion.html
    ST_MEM_UNION("ST_MEM_UNION", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    // https://postgis.net/docs/manual-dev/ST_Buffer.html
    ST_BUFFER("ST_BUFFER", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY, PostgresDataType.INT),

    // https://postgis.net/docs/manual-dev/ST_ConvexHull.html
    ST_CONVEX_HULL("ST_CONVEXHULL", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    // https://postgis.net/docs/manual-dev/ST_Difference.html A - ST_Intersection（A，B）
    ST_DIFFERENCE("ST_DIFFERENCE", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    ST_SYM_DIFFERENCE("ST_SYMDIFFERENCE", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    // https://postgis.net/docs/manual-dev/ST_Envelope.html
    ST_ENVELOPE("ST_ENVELOPE", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    ST_BOUNDARY("ST_BOUNDARY", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    ST_EXTERIOR_RING("ST_EXTERIORRING", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    ST_INTERSECTION("ST_INTERSECTION", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    ST_MAKE_VALID("ST_MAKEVALID", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    ST_TRANSLATE("ST_TRANSLATE", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY, PostgresDataType.INT, PostgresDataType.INT),
    //    // https://postgis.net/docs/manual-dev/ST_ClosestPoint.html
    ST_CLOSEST_POINT("ST_CLOSESTPOINT", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),
    //
//    // https://postgis.net/docs/manual-dev/ST_ShortestLine.html
    ST_SHORTEST_LINE("ST_SHORTESTLINE", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    ST_CENTROID("ST_CENTROID", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),
    ST_POINT_ON_SURFACE("ST_POINTONSURFACE", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY);


    private final String functionName;
    private final PostgresSchema.PostgresDataType returnType;
    private final PostgresSchema.PostgresDataType[] argTypes;
    PostgresGeomConstructFunction(String functionName, PostgresDataType returnType, PostgresDataType... indexType) {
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

    public static List<PostgresGeomConstructFunction> getSupportedFunctions(PostgresDataType type) {
        List<PostgresGeomConstructFunction> functions = new ArrayList<>();
        for (PostgresGeomConstructFunction func : values()) {
            if (func.isCompatibleWithReturnType(type)) {
                functions.add(func);
            }
        }
        return functions;
    }

}
