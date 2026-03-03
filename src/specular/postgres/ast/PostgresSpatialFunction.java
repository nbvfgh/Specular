package specular.postgres.ast;

import specular.postgres.PostgresSchema.PostgresDataType;
import specular.postgres.gen.spatial.PostgresExpressionGeneratorWithSpatial;

import java.util.ArrayList;
import java.util.List;

public enum PostgresSpatialFunction implements PostgresExpression{

    ST_GEOM_FROM_TEXT("ST_GEOMFROMTEXT", PostgresDataType.GEOMETRY, PostgresDataType.TEXT),

    // https://postgis.net/docs/manual-dev/ST_Union.html A+B
    ST_UNION_2INPUT_VARIANT("ST_UNION", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),
    ST_UNION_AGGREGATE_VARIANT("ST_UNION", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY){
        @Override
        public List<PostgresExpression> getEqual(PostgresExpression... args){
            List<PostgresExpression> equivalentExpressions = new ArrayList<>();

            PostgresExpression memUnion = new PostgresFunction(ST_MEM_UNION, args[0]);

            equivalentExpressions.add(memUnion);

            return equivalentExpressions;
        }

        @Override
        public int getEquivalentTransform(){
            return 1;
        }
    },

    // https://postgis.net/docs/manual-dev/ST_UnaryUnion.html
    // used to fix MultiPolygons which are invalid due to overlapping components.
    ST_UNARY_UNION("ST_UNARYUNION", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    // https://postgis.net/docs/manual-dev/ST_MemUnion.html
    ST_MEM_UNION("ST_MEM_UNION", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY){
        @Override
        public List<PostgresExpression> getEqual(PostgresExpression... args){
            List<PostgresExpression> equivalentExpressions = new ArrayList<>();

            PostgresExpression memUnion = new PostgresFunction(ST_UNION_AGGREGATE_VARIANT, args[0]);

            equivalentExpressions.add(memUnion);

            return equivalentExpressions;
        }

        @Override
        public int getEquivalentTransform(){
            return 1;
        }
    },

    // https://postgis.net/docs/manual-dev/ST_Buffer.html
    ST_BUFFER("ST_BUFFER", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY, PostgresDataType.INT),

    // https://postgis.net/docs/manual-dev/ST_ConvexHull.html
    ST_CONVEX_HULL("ST_CONVEXHULL", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    ST_CONCAVEHULL("ST_CONCAVEHULL", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    // https://postgis.net/docs/manual-dev/ST_Difference.html A - ST_Intersection（A，B）
    ST_DIFFERENCE("ST_DIFFERENCE", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY){
        @Override
        public List<PostgresExpression> getEqual(PostgresExpression... args){
            List<PostgresExpression> equivalentExpressions = new ArrayList<>();

            PostgresExpression intersection = new PostgresFunction(ST_INTERSECTION, args[0], args[1]);
            PostgresExpression difference = new PostgresFunction(ST_DIFFERENCE, args[0], intersection);

            equivalentExpressions.add(difference);

            return equivalentExpressions;
        }

        @Override
        public int getEquivalentTransform(){
            return 1;
        }
    },

    ST_SYM_DIFFERENCE("ST_SYMDIFFERENCE", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY){
        @Override
        public List<PostgresExpression> getEqual(PostgresExpression... args){
            List<PostgresExpression> equivalentExpressions = new ArrayList<>();

            // (A-Int(A, B)) + (B-Int(A, B))
            PostgresExpression intersectionOfAB = new PostgresFunction(ST_INTERSECTION, args[0], args[1]);
            PostgresExpression differenceA = new PostgresFunction(ST_DIFFERENCE, args[0], intersectionOfAB);
            PostgresExpression differenceB = new PostgresFunction(ST_DIFFERENCE, args[1], intersectionOfAB);
            PostgresExpression union = new PostgresFunction(ST_UNION_2INPUT_VARIANT, differenceA, differenceB);

            equivalentExpressions.add(union);

            // (A + B) - Int(A, B)
            PostgresExpression unionOfAB = new PostgresFunction(ST_UNION_AGGREGATE_VARIANT, args[0], args[1]);
            PostgresExpression difference = new PostgresFunction(ST_DIFFERENCE, unionOfAB, intersectionOfAB);

            equivalentExpressions.add(difference);
            return equivalentExpressions;
        }
        @Override
        public int getEquivalentTransform(){
            return 2;
        }
    },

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
    ST_POINT_ON_SURFACE("ST_POINTONSURFACE", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    // https://postgis.net/docs/manual-dev/ST_Area.html
    ST_AREA("ST_AREA", PostgresDataType.FLOAT, PostgresDataType.GEOMETRY),

    // 0 for POINT, 1 for LINESTRING, 2 for POLYGON, and the largest dimension of the components of a GEOMETRYCOLLECTION.
    ST_DIMENSION("ST_DIMENSION", PostgresDataType.INT, PostgresDataType.GEOMETRY),

//    ST_IS_VALID("ST_ISVALID", PostgresDataType.BOOLEAN, PostgresDataType.GEOM),
//    ST_IS_CLOSED("ST_ISCLOSED", PostgresDataType.BOOLEAN, PostgresDataType.GEOM),
    ST_IS_EMPTY("ST_ISEMPTY", PostgresDataType.BOOLEAN, PostgresDataType.GEOMETRY),
//    ST_IS_SIMPLE("ST_ISSIMPLE", PostgresDataType.BOOLEAN, PostgresDataType.GEOM),
//    ST_IS_RING("ST_ISRING", PostgresDataType.BOOLEAN, PostgresDataType.GEOM),

    ST_PERIMETER("ST_PERIMETER", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    ST_LENGTH("ST_LENGTH", PostgresDataType.FLOAT, PostgresDataType.GEOMETRY),


    ST_DISTANCE("ST_DISTANCE", PostgresDataType.FLOAT, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY){
        @Override
        public List<PostgresExpression> getEqual(PostgresExpression... args){
            List<PostgresExpression> equivalentExpressions = new ArrayList<>();

            // length of shortestLine
            PostgresExpression shortestLine = new PostgresFunction(ST_SHORTEST_LINE, args[0], args[1]);
            PostgresExpression length = new PostgresFunction(ST_LENGTH, shortestLine);
            equivalentExpressions.add(length);

            // distance of closestPoint
            PostgresExpression closestPoint = new PostgresFunction(ST_CLOSEST_POINT, args[0], args[1]);
            PostgresExpression distance = new PostgresFunction(ST_DIFFERENCE, closestPoint, args[1]);
            equivalentExpressions.add(distance);

            // A <-> B
            PostgresExpression distancePredicate = new PostgresBinaryArithmeticOperation(args[0], args[1],
                    PostgresBinaryArithmeticOperation.PostgresBinaryOperator.Distance);
            equivalentExpressions.add(distancePredicate);

            return equivalentExpressions;
        }
        @Override
        public int getEquivalentTransform(){
            return 3;
        }
    },

    ST_MAX_DISTANCE("ST_MAXDISTANCE", PostgresDataType.FLOAT, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    // https://postgis.net/docs/manual-dev/ST_Contains.html
    // ST_Contains(A, B) ⇔ (A ⋂ B = B) ∧ (Int(A) ⋂ Int(B) ≠ ∅)
    ST_CONTAINS("ST_CONTAINS", PostgresDataType.BOOLEAN, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY){
        @Override
        public List<PostgresExpression> getEqual(PostgresExpression... args){
            List<PostgresExpression> equivalentExpressions = new ArrayList<>();

            PostgresExpression internalIntersection = PostgresExpressionGeneratorWithSpatial.generateIntersectionBothInternal(
                    args[0], args[1]);
            PostgresExpression internalIntersectionIsNotEmpty = new PostgresPrefixOperation(new PostgresFunction(ST_IS_EMPTY, internalIntersection),
                    PostgresPrefixOperation.PrefixOperator.NOT);

            PostgresExpression intersection = new PostgresFunction(ST_INTERSECTION, args[0], args[1]);
            PostgresExpression intersectionEqualB = new PostgresFunction(ST_EQUALS, intersection, args[1]);

            equivalentExpressions.add(new PostgresBinaryLogicalOperation(intersectionEqualB, internalIntersectionIsNotEmpty,
                    PostgresBinaryLogicalOperation.BinaryLogicalOperator.AND));


            // Within(B, A)
            PostgresExpression within = new PostgresFunction(ST_WITHIN, args[1], args[0]);

            equivalentExpressions.add(within);

            return equivalentExpressions;
        }
        @Override
        public int getEquivalentTransform(){
            return 2;
        }
    },


    // ST_ContainsProperly(A, B) ⇔ Int(A) ⋂ B = B
    ST_ContainsProperly("ST_ContainsProperly", PostgresDataType.BOOLEAN, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY) {
        @Override
        public List<PostgresExpression> getEqual(PostgresExpression... args) {
            List<PostgresExpression> equivalentExpressions = new ArrayList<>();

            PostgresExpression internalIntersection = PostgresExpressionGeneratorWithSpatial.generateIntersectionAInternal(
                    args[0], args[1]);

            PostgresExpression internalIntersectionEqualB = new PostgresFunction(ST_EQUALS, internalIntersection, args[1]);
            equivalentExpressions.add(internalIntersectionEqualB);

            return equivalentExpressions;
        }
        @Override
        public int getEquivalentTransform(){
            return 1;
        }
    },

    // https://postgis.net/docs/manual-dev/ST_Crosses.html
    // ST_Crosses(A, B) ⇔ (dim( Int(A) ⋂ Int(B) ) < max( dim( Int(A) ), dim( Int(B) ) )) ∧ (A ⋂ B ≠ A) ∧ (A ⋂ B ≠ B)
    ST_CROSSES("ST_CROSSES", PostgresDataType.BOOLEAN, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY){
        @Override
        public List<PostgresExpression> getEqual(PostgresExpression... args){
            List<PostgresExpression> equivalentExpressions = new ArrayList<>();

            //
            PostgresExpression internalIntersection = PostgresExpressionGeneratorWithSpatial.generateIntersectionBothInternal(
                    args[0], args[1]);
            PostgresExpression dimOfIntersection = new PostgresFunction(ST_DIMENSION, internalIntersection);
            PostgresExpression dimOfA = new PostgresFunction(ST_DIMENSION, PostgresExpressionGeneratorWithSpatial.generateInternal(args[0]));
            PostgresExpression dimOfB = new PostgresFunction(ST_DIMENSION, PostgresExpressionGeneratorWithSpatial.generateInternal(args[1]));

            PostgresExpression intersectionLessThanAOrB = new PostgresBinaryLogicalOperation(
                    new PostgresBinaryComparisonOperation(dimOfIntersection, dimOfA, PostgresBinaryComparisonOperation.PostgresBinaryComparisonOperator.LESS),
                    new PostgresBinaryComparisonOperation(dimOfIntersection, dimOfB, PostgresBinaryComparisonOperation.PostgresBinaryComparisonOperator.LESS),
                    PostgresBinaryLogicalOperation.BinaryLogicalOperator.OR);

            PostgresExpression intersection = new PostgresFunction(ST_INTERSECTION, args[0], args[1]);

            PostgresExpression isNotEqualA = new PostgresPrefixOperation(new PostgresFunction(ST_EQUALS, intersection, args[0]),
                    PostgresPrefixOperation.PrefixOperator.NOT);
            PostgresExpression isNotEqualB = new PostgresPrefixOperation(new PostgresFunction(ST_EQUALS, intersection, args[1]),
                    PostgresPrefixOperation.PrefixOperator.NOT);

            PostgresExpression expr1 = new PostgresBinaryLogicalOperation(intersectionLessThanAOrB, isNotEqualA, PostgresBinaryLogicalOperation.BinaryLogicalOperator.AND);
            equivalentExpressions.add(new PostgresBinaryLogicalOperation(expr1, isNotEqualB, PostgresBinaryLogicalOperation.BinaryLogicalOperator.AND));

            return equivalentExpressions;
        }
        @Override
        public int getEquivalentTransform(){
            return 1;
        }
    },

    // https://postgis.net/docs/manual-dev/ST_Disjoint.html
    // ST_Disjoint（A， B） ⇔ A ⋂ B = ∅
    ST_DISJOINT("ST_DISJOINT", PostgresDataType.BOOLEAN, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY){
        @Override
        public List<PostgresExpression> getEqual(PostgresExpression... args){
            List<PostgresExpression> equivalentExpressions = new ArrayList<>();

            // intersection empty
            PostgresExpression intersection = new PostgresFunction(ST_INTERSECTION, args[0], args[1]);
            equivalentExpressions.add(new PostgresFunction(ST_IS_EMPTY, intersection));

            // not intersects
            PostgresExpression notIntersects = new PostgresPrefixOperation(
                    new PostgresFunction(ST_INTERSECTS, args[0], args[1]), PostgresPrefixOperation.PrefixOperator.NOT);
            equivalentExpressions.add(notIntersects);

            return equivalentExpressions;
        }
        @Override
        public int getEquivalentTransform(){
            return 2;
        }
    },

    // https://postgis.net/docs/manual-dev/ST_Equals.html Returns true if the given geometries are "topologically equal"
    // ST_Equals（A， B） ⇔ A = B ⇔ ST_Within（A，B） ∧ ST_Within（B，A）
    ST_EQUALS("ST_EQUALS", PostgresDataType.BOOLEAN, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY){
        @Override
        public List<PostgresExpression> getEqual(PostgresExpression... args){
            List<PostgresExpression> equivalentExpressions = new ArrayList<>();

            // ST_Within（A，B） ∧ ST_Within（B，A）
            PostgresExpression withinAB = new PostgresFunction(ST_WITHIN, args[0], args[1]);
            PostgresExpression withinBA = new PostgresFunction(ST_WITHIN, args[1], args[0]);
            equivalentExpressions.add(new PostgresBinaryLogicalOperation(withinBA, withinAB,
                    PostgresBinaryLogicalOperation.BinaryLogicalOperator.AND));

            // ST_Contains（A，B） ∧ ST_Contains（B，A）
            PostgresExpression containsAB = new PostgresFunction(ST_CONTAINS, args[0], args[1]);
            PostgresExpression containsBA = new PostgresFunction(ST_CONTAINS, args[1], args[0]);
            equivalentExpressions.add(new PostgresBinaryLogicalOperation(containsAB, containsBA,
                    PostgresBinaryLogicalOperation.BinaryLogicalOperator.AND));

            return equivalentExpressions;
        }
        @Override
        public int getEquivalentTransform(){
            return 2;
        }
    },

    // https://postgis.net/docs/manual-dev/ST_Intersects.html
    // ST_Intersects（A， B） ⇔ A ⋂ B ≠ ∅
    ST_INTERSECTS("ST_INTERSECTS", PostgresDataType.BOOLEAN, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY){
        @Override
        public List<PostgresExpression> getEqual(PostgresExpression... args){
            List<PostgresExpression> equivalentExpressions = new ArrayList<>();

            // intersection not empty
            PostgresExpression intersection = new PostgresFunction(ST_INTERSECTION, args[0], args[1]);
            equivalentExpressions.add(new PostgresPrefixOperation(
                    new PostgresFunction(ST_IS_EMPTY, intersection), PostgresPrefixOperation.PrefixOperator.NOT));

            // not disjoint
            PostgresExpression notIntersects = new PostgresPrefixOperation(
                    new PostgresFunction(ST_DISJOINT, args[0], args[1]), PostgresPrefixOperation.PrefixOperator.NOT);
            equivalentExpressions.add(notIntersects);

            return equivalentExpressions;
        }
        @Override
        public int getEquivalentTransform(){
            return 2;
        }
    },

    // https://postgis.net/docs/manual-dev/ST_OrderingEquals.html
    // Returns t (TRUE) if the geometries are equal and the coordinates are in the same order
    ST_ORDERING_EQUALS("ST_ORDERINGEQUALS", PostgresDataType.BOOLEAN, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    // https://postgis.net/docs/manual-dev/ST_Overlaps.html
    // ST_Overlaps(A, B) ⇔ ( dim(A) = dim(B) = dim( Int(A) ⋂ Int(B) )) ∧ (A ⋂ B ≠ A) ∧ (A ⋂ B ≠ B)
    ST_OVERLAPS("ST_OVERLAPS", PostgresDataType.BOOLEAN, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY){
        @Override
        public List<PostgresExpression> getEqual(PostgresExpression... args){
            List<PostgresExpression> equivalentExpressions = new ArrayList<>();
            PostgresExpression dimensionA = new PostgresFunction(ST_DIMENSION, args[0]);
            PostgresExpression dimensionB = new PostgresFunction(ST_DIMENSION, args[1]);
            PostgresExpression dimensionIn = new PostgresFunction(ST_DIMENSION,
                    PostgresExpressionGeneratorWithSpatial.generateIntersectionBothInternal(args[0], args[1]));

            // dimension A = dimension B
            PostgresExpression aEqualB = new PostgresBinaryComparisonOperation(dimensionA, dimensionB,
                    PostgresBinaryComparisonOperation.PostgresBinaryComparisonOperator.EQUALS);

            // dimension A = dimension In
            PostgresExpression bEqualIn = new PostgresBinaryComparisonOperation(dimensionA, dimensionIn,
                    PostgresBinaryComparisonOperation.PostgresBinaryComparisonOperator.EQUALS);

            // dimension A = dimension B and dimension A = dimension In
            PostgresExpression aEqualBEqualIn = new PostgresBinaryLogicalOperation(aEqualB, bEqualIn,
                    PostgresBinaryLogicalOperation.BinaryLogicalOperator.AND);


            PostgresExpression intersection = new PostgresFunction(ST_INTERSECTION, args[0], args[1]);
            PostgresExpression intersectionIsNotEqualA = new PostgresPrefixOperation(
                    new PostgresFunction(ST_EQUALS, intersection, args[0]), PostgresPrefixOperation.PrefixOperator.NOT);
            PostgresExpression intersectionIsNotEqualB = new PostgresPrefixOperation(
                    new PostgresFunction(ST_EQUALS, intersection, args[1]), PostgresPrefixOperation.PrefixOperator.NOT);

            PostgresExpression aEqualBEqualInAndIntersectionIsNotEqualA = new PostgresBinaryLogicalOperation(
                    aEqualBEqualIn, intersectionIsNotEqualA, PostgresBinaryLogicalOperation.BinaryLogicalOperator.AND);
            equivalentExpressions.add(new PostgresBinaryLogicalOperation(intersectionIsNotEqualB,
                    aEqualBEqualInAndIntersectionIsNotEqualA, PostgresBinaryLogicalOperation.BinaryLogicalOperator.AND));
            return equivalentExpressions;
        }
        @Override
        public int getEquivalentTransform(){
            return 1;
        }
    },

    // https://postgis.net/docs/manual-dev/ST_Touches.html
    // ST_Touches（A， B） ⇔ （Int（A） ⋂ Int（B） = ∅） ∧ （A ⋂ B ≠ ∅）
    ST_TOUCHES("ST_TOUCHES", PostgresDataType.BOOLEAN, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY){
        @Override
        public List<PostgresExpression> getEqual(PostgresExpression... args){
            List<PostgresExpression> equivalentExpressions = new ArrayList<>();

            // internalIntersection is empty && intersection is not empty
            PostgresExpression intersection = new PostgresFunction(ST_INTERSECTION, args[0], args[1]);
            PostgresExpression internalIntersection = PostgresExpressionGeneratorWithSpatial.generateIntersectionBothInternal(
                    args[0], args[1]);
            PostgresExpression intersectionIsEmptyAndIntersectionIsNotEmpty = new PostgresBinaryLogicalOperation(
                    new PostgresFunction(ST_IS_EMPTY, internalIntersection),
                    new PostgresPrefixOperation(new PostgresFunction(ST_IS_EMPTY, intersection), PostgresPrefixOperation.PrefixOperator.NOT),
                    PostgresBinaryLogicalOperation.BinaryLogicalOperator.AND);

            equivalentExpressions.add(intersectionIsEmptyAndIntersectionIsNotEmpty);

            return equivalentExpressions;
        }
        @Override
        public int getEquivalentTransform(){
            return 1;
        }
    },

    // https://postgis.net/docs/manual-dev/ST_Within.html
    // ST_Within(A, B) ⇔ (A ⋂ B = A) ∧ (Int(A) ⋂ Int(B) ≠ ∅)
    ST_WITHIN("ST_WITHIN", PostgresDataType.BOOLEAN, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY){
        @Override
        public List<PostgresExpression> getEqual(PostgresExpression... args){
            List<PostgresExpression> equivalentExpressions = new ArrayList<>();

            // internalIntersection is not empty && intersection is equal A
            PostgresExpression intersection = new PostgresFunction(ST_INTERSECTION, args[0], args[1]);
            PostgresExpression internalIntersection = PostgresExpressionGeneratorWithSpatial.generateIntersectionBothInternal(
                    args[0], args[1]);
            PostgresExpression intersectionEqualA = new PostgresFunction(ST_EQUALS, intersection, args[0]);
            PostgresExpression internalIntersectionIsNotEmpty = new PostgresPrefixOperation(
                    new PostgresFunction(ST_IS_EMPTY, internalIntersection),
                    PostgresPrefixOperation.PrefixOperator.NOT);

            equivalentExpressions.add(new PostgresBinaryLogicalOperation(intersectionEqualA, internalIntersectionIsNotEmpty,
                    PostgresBinaryLogicalOperation.BinaryLogicalOperator.AND));

            // contains(B, A)
            PostgresExpression containsBA = new PostgresFunction(ST_CONTAINS, args[1], args[0]);
            equivalentExpressions.add(containsBA);

            return equivalentExpressions;
        }
        @Override
        public int getEquivalentTransform(){
            return 2;
        }
    },

    // https://postgis.net/docs/manual-dev/ST_CoveredBy.html
    //  ST_CoveredBy(A, B) ⇔ A ⋂ B = A
    ST_COVERED_BY("ST_COVEREDBY", PostgresDataType.BOOLEAN, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY){
        @Override
        public List<PostgresExpression> getEqual(PostgresExpression... args){
            List<PostgresExpression> equivalentExpressions = new ArrayList<>();

            PostgresExpression intersection = new PostgresFunction(ST_INTERSECTION, args[0], args[1]);
            PostgresExpression intersectionEqualA = new PostgresFunction(ST_EQUALS, intersection, args[0]);
            equivalentExpressions.add(intersectionEqualA);

            PostgresExpression coversBA = new PostgresFunction(ST_COVERS, args[1], args[0]);
            equivalentExpressions.add(coversBA);

            return equivalentExpressions;
        }
        @Override
        public int getEquivalentTransform(){
            return 2;
        }
    },

    // https://postgis.net/docs/manual-dev/ST_Covers.html
    // ST_Covers（A， B） ⇔ A ⋂ B = B
    ST_COVERS("ST_COVERS", PostgresDataType.BOOLEAN, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY){
        @Override
        public List<PostgresExpression> getEqual(PostgresExpression... args){
            List<PostgresExpression> equivalentExpressions = new ArrayList<>();

            PostgresExpression intersection = new PostgresFunction(ST_INTERSECTION, args[0], args[1]);
            PostgresExpression intersectionEqualB = new PostgresFunction(ST_EQUALS, intersection, args[1]);
            equivalentExpressions.add(intersectionEqualB);

            PostgresExpression coveredByBA = new PostgresFunction(ST_COVERED_BY, args[1], args[0]);
            equivalentExpressions.add(coveredByBA);

            return equivalentExpressions;
        }
        @Override
        public int getEquivalentTransform(){
            return 2;
        }
    },

    // https://postgis.net/docs/manual-dev/ST_DWithin.html
    // Returns true if the geometries are within a given distance
    ST_DISTANCE_WITHIN("ST_DWITHIN", PostgresDataType.BOOLEAN, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY, PostgresDataType.FLOAT){
        @Override
        public List<PostgresExpression> getEqual(PostgresExpression... args){
            List<PostgresExpression> equivalentExpressions = new ArrayList<>();

            PostgresExpression distance = new PostgresFunction(ST_DISTANCE, args[0], args[1]);

            equivalentExpressions.add(new PostgresBinaryComparisonOperation(distance, args[2],
                    PostgresBinaryComparisonOperation.PostgresBinaryComparisonOperator.LESS_EQUALS));

            return equivalentExpressions;
        }
        @Override
        public int getEquivalentTransform(){
            return 1;
        }
    },

    ST_DISTANCE_FULLY_WITHIN("ST_DFULLYWITHIN", PostgresDataType.BOOLEAN, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY, PostgresDataType.FLOAT){
        @Override
        public List<PostgresExpression> getEqual(PostgresExpression... args){
            List<PostgresExpression> equivalentExpressions = new ArrayList<>();

            PostgresExpression distance = new PostgresFunction(ST_DISTANCE, args[0], args[1]);

            equivalentExpressions.add(new PostgresBinaryComparisonOperation(distance, args[2],
                    PostgresBinaryComparisonOperation.PostgresBinaryComparisonOperator.LESS_EQUALS));

            PostgresExpression dFullyWithin = new PostgresFunction(ST_3D_DISTANCE_FULLY_WITHIN, args[0], args[1]);
            equivalentExpressions.add(dFullyWithin);

            return equivalentExpressions;
        }
        @Override
        public int getEquivalentTransform(){
            return 2;
        }
    },

    ST_3D_DISTANCE_FULLY_WITHIN("ST_3DDFULLYWITHIN", PostgresDataType.BOOLEAN, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY, PostgresDataType.FLOAT),
    ST_3D_CLOSEST_POINT("ST_3DCLOSTESTPOINT", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),
    CG_3D_CONCAVEHULL("CG_3DConvexHull", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),

    CG_3D_AREA("CG_3DArea", PostgresDataType.FLOAT, PostgresDataType.GEOMETRY),
    CG_3D_DIFFERENCE("CG_3DDifference", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),
    CG_3D_INTERSECTION("CG_3DIntersection", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),
    CG_3D_UNION("CG_3DUnion", PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY, PostgresDataType.GEOMETRY),
    CG_VOLUME("CG_Volume", PostgresDataType.FLOAT, PostgresDataType.GEOMETRY);

    private final String functionName;
    private final PostgresDataType returnType;
    private final PostgresDataType[] argTypes;


    PostgresSpatialFunction(String functionName, PostgresDataType returnType, PostgresDataType... indexType) {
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
    public PostgresDataType getReturnType(){
        return returnType;
    }
    public int getEquivalentTransform(){
        return 0;
    }



    public static List<PostgresSpatialFunction> getSupportedFunctions(PostgresDataType type) {
        List<PostgresSpatialFunction> functions = new ArrayList<>();
        for (PostgresSpatialFunction func : values()) {
            if (func.isCompatibleWithReturnType(type)) {
                functions.add(func);
            }
        }
        return functions;
    }


    public List<PostgresExpression> getEqual(PostgresExpression... args){
        return List.of();
    }
}
