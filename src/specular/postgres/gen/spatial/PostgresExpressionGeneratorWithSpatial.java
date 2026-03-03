package specular.postgres.gen.spatial;

import specular.IgnoreMeException;
import specular.Randomly;
import specular.common.gen.ExpressionGenerator;
import specular.common.gen.GeometryGenerator;
import specular.common.gen.SpatialExpressionGenerator;
import specular.common.schema.AbstractTables;
import specular.postgres.PostgresGlobalState;
import specular.postgres.PostgresProvider;
import specular.postgres.PostgresSchema;
import specular.postgres.ast.*;
import specular.postgres.gen.PostgresExpressionGenerator;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class PostgresExpressionGeneratorWithSpatial implements ExpressionGenerator<PostgresExpression>,
        SpatialExpressionGenerator<PostgresSelect, PostgresJoin, PostgresExpression, PostgresSchema.PostgresTable, PostgresSchema.PostgresColumn> {
    private final int maxDepth;

    private final Randomly r;

    private List<PostgresSchema.PostgresColumn> columns;

    private List<PostgresSchema.PostgresTable> targetTables;

    private PostgresSchema.PostgresRowValue rw;

    private boolean expectedResult;

    private static final GeometryGenerator geometryGenerator = new GeometryGenerator();

    private boolean allowAggregateFunctions;

    private final Map<String, Character> functionsAndTypes;

    private final List<Character> allowedFunctionTypes;

    private Integer aliasIndex;

    public PostgresExpressionGeneratorWithSpatial(PostgresGlobalState globalState) {
        this.r = globalState.getRandomly();
        this.maxDepth = globalState.getOptions().getMaxExpressionDepth();
        this.functionsAndTypes = globalState.getFunctionsAndTypes();
        this.allowedFunctionTypes = globalState.getAllowedFunctionTypes();
        this.aliasIndex = 0;
    }

    @Override
    public PostgresExpressionGeneratorWithSpatial setTablesAndColumns(AbstractTables<PostgresSchema.PostgresTable, PostgresSchema.PostgresColumn> tables) {
        this.targetTables = tables.getTables();
        this.columns = tables.getColumns();
        return this;
    }

    @Override
    public PostgresExpression generateBooleanExpression() {
        return generateExpression(PostgresSchema.PostgresDataType.BOOLEAN);
    }

    public List<PostgresExpression> generateFetchColumns(boolean shouldCreateDummy) {
        if (shouldCreateDummy && Randomly.getBooleanWithRatherLowProbability()) {
            return List.of(new PostgresColumnValue(PostgresSchema.PostgresColumn.createDummy("*"), null));
        }
        List<PostgresExpression> fetchColumns = new ArrayList<>();

        PostgresSpatialFunction topoFunction =  Randomly.fromList(Arrays.stream(PostgresSpatialFunction.values())
                .filter(f -> f.getEquivalentTransform() != 0 && f.getReturnType() == PostgresSchema.PostgresDataType.BOOLEAN)
                .collect(Collectors.toList()));
        PostgresExpression[] arguments = topoFunction.getArguments(this, 0);
        fetchColumns.add(new PostgresFunction(topoFunction, arguments));
        fetchColumns.add(topoFunction.getEqual(arguments).get(0));

        return fetchColumns;
    }
    public PostgresExpression generateExpression(PostgresSchema.PostgresDataType dataType) {
        return generateExpression(0, dataType);
    }

    public static PostgresExpression generateExpression(PostgresGlobalState globalState, PostgresSchema.PostgresDataType type) {
        return new PostgresExpressionGenerator(globalState).generateExpression(0, type);
    }

    public PostgresExpressionGeneratorWithSpatial setColumns(List<PostgresSchema.PostgresColumn> columns) {
        this.columns = columns;
        return this;
    }

    public PostgresExpression generateExpression(int depth, PostgresSchema.PostgresDataType originalType) {
        return generateExpressionInternal(depth, originalType);
    }

    public static PostgresExpression generateExpression(PostgresGlobalState globalState, List<PostgresSchema.PostgresColumn> columns,
                                                        PostgresSchema.PostgresDataType type) {
        return new PostgresExpressionGeneratorWithSpatial(globalState).setColumns(columns).generateExpression(0, type);
    }

    public PostgresExpression generateExpression(int depth) {
        return generateExpression(depth, PostgresSchema.PostgresDataType.getRandomTypeExceptGeom());
    }

    public static PostgresExpression generateExpression(PostgresGlobalState globalState, List<PostgresSchema.PostgresColumn> columns) {
        return new PostgresExpressionGeneratorWithSpatial(globalState).setColumns(columns).generateExpression(0);
    }

    public static PostgresExpression generateBoundary(PostgresExpression postgresExpression){
        return new PostgresFunction(PostgresSpatialFunction.ST_BOUNDARY,
                new PostgresFunction(PostgresSpatialFunction.ST_UNARY_UNION, postgresExpression));
    }

    public static PostgresExpression generateInternal(PostgresExpression postgresExpression) {
        PostgresExpression unaryUnion = new PostgresFunction(PostgresSpatialFunction.ST_UNARY_UNION, postgresExpression);
        return new PostgresFunction(PostgresSpatialFunction.ST_DIFFERENCE, postgresExpression,
                new PostgresFunction(PostgresSpatialFunction.ST_BOUNDARY, unaryUnion));
    }

    public static PostgresExpression generateIntersection(PostgresExpression geomA, PostgresExpression geomB) {
        return new PostgresFunction(PostgresSpatialFunction.ST_INTERSECTION, geomA, geomB);
    }

    public static PostgresExpression generateIntersectionBothInternal(PostgresExpression geomA, PostgresExpression geomB) {
        PostgresExpression boundaries = new PostgresFunction(PostgresSpatialFunction.ST_UNION_2INPUT_VARIANT,
                generateBoundary(geomA), generateBoundary(geomB));
        return new PostgresFunction(PostgresSpatialFunction.ST_DIFFERENCE, generateIntersection(geomA, geomB),
                boundaries);
    }

    public static PostgresExpression generateIntersectionAInternal(PostgresExpression geomA, PostgresExpression geomB) {
        return new PostgresFunction(PostgresSpatialFunction.ST_DIFFERENCE, generateIntersection(geomA, geomB),
                generateBoundary(geomA));
    }

    public static PostgresExpression generateIntersectionBInternal(PostgresExpression geomA, PostgresExpression geomB) {
        return new PostgresFunction(PostgresSpatialFunction.ST_DIFFERENCE, generateIntersection(geomA, geomB),
                generateBoundary(geomA));
    }

    private PostgresExpression generateExpressionInternal(int depth, PostgresSchema.PostgresDataType dataType) throws AssertionError {

        if (allowAggregateFunctions && Randomly.getBoolean()) {
            allowAggregateFunctions = false; // aggregate function calls cannot be nested
            return getAggregate(dataType);
        }

        switch (dataType) {
            case GEOMETRY:
                return generateGeomConstant();
            case BOOLEAN:
                return generateBooleanExpression(depth);
            case INT:
                return generateIntExpression(depth);
            case TEXT:
            case BIT:
            case FLOAT:
                return new PostgresConstant.IntConstant(r.getInteger());
            default:
                throw new AssertionError(dataType);
        }

    }

    private PostgresExpression getSpatialAggregate(PostgresSchema.PostgresDataType dataType) {
        List<PostgresSpatialAggregate.PostgresSpatialAggregateFunction> aggregates = PostgresSpatialAggregate.PostgresSpatialAggregateFunction.getAggregates(dataType);
        PostgresSpatialAggregate.PostgresSpatialAggregateFunction agg = Randomly.fromList(aggregates);
        return generateArgsForSpatialAggregate(dataType, agg);
    }

    public PostgresSpatialAggregate generateArgsForSpatialAggregate(PostgresSchema.PostgresDataType dataType, PostgresSpatialAggregate.PostgresSpatialAggregateFunction agg) {
        List<PostgresSchema.PostgresDataType> types = agg.getTypes(dataType);
        List<PostgresExpression> args = new ArrayList<>();
        for (PostgresSchema.PostgresDataType argType : types) {
            args.add(generateExpression(argType));
        }
        return new PostgresSpatialAggregate(args, agg);
    }
    private PostgresExpression getAggregate(PostgresSchema.PostgresDataType dataType) {
        List<PostgresAggregate.PostgresAggregateFunction> aggregates = PostgresAggregate.PostgresAggregateFunction.getAggregates(dataType);
        PostgresAggregate.PostgresAggregateFunction agg = Randomly.fromList(aggregates);
        return generateArgsForAggregate(dataType, agg);
    }

    public PostgresAggregate generateArgsForAggregate(PostgresSchema.PostgresDataType dataType, PostgresAggregate.PostgresAggregateFunction agg) {
        List<PostgresSchema.PostgresDataType> types = agg.getTypes(dataType);
        List<PostgresExpression> args = new ArrayList<>();
        for (PostgresSchema.PostgresDataType argType : types) {
            args.add(generateExpression(argType));
        }
        return new PostgresAggregate(args, agg);
    }

    private enum IntExpression {
        FUNCTION, BINARY_ARITHMETIC_EXPRESSION
    }

    private PostgresExpression generateIntExpression(int depth) {
        IntExpression option;
        List<IntExpression> validOptions = new ArrayList<>(Arrays.asList(IntExpression.values()));
        option = Randomly.fromList(validOptions);
        switch (option) {
            case FUNCTION:
                return generateFunction(depth + 1, PostgresSchema.PostgresDataType.INT);
            case BINARY_ARITHMETIC_EXPRESSION:
                return new PostgresBinaryArithmeticOperation(generateExpression(depth + 1, PostgresSchema.PostgresDataType.INT),
                        generateExpression(depth + 1, PostgresSchema.PostgresDataType.INT), PostgresBinaryArithmeticOperation.PostgresBinaryOperator.getRandom());
            default:
                throw new AssertionError();
        }
    }
    private PostgresExpression generateGeomConstant() {
        return new PostgresColumnValue(Randomly.fromList(this.columns), null);
    }


    public static PostgresExpression generateConstant(Randomly r, PostgresSchema.PostgresDataType type) {
        switch (type) {
            case INT:
                return PostgresConstant.createIntConstant(r.getInteger());
            case BOOLEAN:
                if (Randomly.getBooleanWithSmallProbability() && !PostgresProvider.generateOnlyKnown) {
                    return PostgresConstant
                            .createTextConstant(Randomly.fromOptions("TR", "TRUE", "FA", "FALSE", "0", "1", "ON", "off"));
                } else {
                    return PostgresConstant.createBooleanConstant(Randomly.getBoolean());
                }
            case FLOAT:
                return PostgresConstant.createDoubleConstant(Randomly.getUncachedDouble(0.1, 100.0));
            default:
                throw new AssertionError(type);
        }
    }


    private PostgresFunction generateSpatialBooleanExpression(int depth) {
        PostgresSpatialFunction topoFunction =  Randomly.fromList(Arrays.stream(PostgresSpatialFunction.values())
                .filter(f -> f.getEquivalentTransform() != 0 && f.getReturnType() == PostgresSchema.PostgresDataType.BOOLEAN)
                .collect(Collectors.toList()));

        return new PostgresFunction(topoFunction, topoFunction.getArguments(this, depth + 1));
    }

    private PostgresExpression generateSpatialGeomExpression(int depth) {
        PostgresSpatialFunction geomFunction =  Randomly.fromList(Arrays.stream(PostgresSpatialFunction.values())
                .filter(f -> f.getReturnType() == PostgresSchema.PostgresDataType.GEOMETRY)
                .collect(Collectors.toList()));

        return new PostgresFunction(geomFunction, geomFunction.getArguments(this, depth + 1));
    }

    private PostgresExpression generateFunction(int depth, PostgresSchema.PostgresDataType type) {
        if (PostgresProvider.generateOnlyKnown || Randomly.getBoolean()) {
            return generateFunctionWithKnownResult(depth, type);
        } else {
            return generateFunctionWithUnknownResult(depth, type);
        }
    }

    private PostgresExpression generateFunctionWithKnownResult(int depth, PostgresSchema.PostgresDataType type) {
        List<PostgresFunction.PostgresFunctionWithResult> functions = Stream.of(PostgresFunction.PostgresFunctionWithResult.values())
                .filter(f -> f.supportsReturnType(type)).collect(Collectors.toList());
        // filters functions by allowed type (STABLE 's', IMMUTABLE 'i', VOLATILE 'v')
        functions = functions.stream().filter(f -> allowedFunctionTypes.contains(functionsAndTypes.get(f.getName())))
                .collect(Collectors.toList());
        if (functions.isEmpty()) {
            throw new IgnoreMeException();
        }
        PostgresFunction.PostgresFunctionWithResult randomFunction = Randomly.fromList(functions);
        int nrArgs = randomFunction.getNrArgs();
        if (randomFunction.isVariadic()) {
            nrArgs += Randomly.smallNumber();
        }
        PostgresSchema.PostgresDataType[] argTypes = randomFunction.getInputTypesForReturnType(type, nrArgs);
        PostgresExpression[] args = new PostgresExpression[nrArgs];
        do {
            for (int i = 0; i < args.length; i++) {
                args[i] = generateExpression(depth + 1, argTypes[i]);
            }
        } while (!randomFunction.checkArguments(args));
        return new PostgresFunction(randomFunction, type, args);
    }

    private PostgresExpression generateFunctionWithUnknownResult(int depth, PostgresSchema.PostgresDataType type) {
        List<PostgresFunctionWithUnknownResult> supportedFunctions = PostgresFunctionWithUnknownResult
                .getSupportedFunctions(type);
        // filters functions by allowed type (STABLE 's', IMMUTABLE 'i', VOLATILE 'v')
        supportedFunctions = supportedFunctions.stream()
                .filter(f -> allowedFunctionTypes.contains(functionsAndTypes.get(f.getName())))
                .collect(Collectors.toList());
        if (supportedFunctions.isEmpty()) {
            throw new IgnoreMeException();
        }
        PostgresFunctionWithUnknownResult randomFunction = Randomly.fromList(supportedFunctions);
        return new PostgresFunction(randomFunction, type, randomFunction.getArguments(type, this, depth + 1));
    }

    private PostgresExpression inOperation(int depth) {
        PostgresSchema.PostgresDataType type = PostgresSchema.PostgresDataType.getRandomTypeExceptGeom();
        PostgresExpression leftExpr = generateExpression(depth + 1, type);
        List<PostgresExpression> rightExpr = new ArrayList<>();
        for (int i = 0; i < Randomly.smallNumber() + 1; i++) {
            rightExpr.add(generateExpression(depth + 1, type));
        }
        return new PostgresInOperation(leftExpr, rightExpr, Randomly.getBoolean());
    }

    private PostgresSchema.PostgresDataType getMeaningfulType() {
        // make it more likely that the expression does not only consist of constant
        // expressions
        if (Randomly.getBooleanWithSmallProbability() || columns == null || columns.isEmpty()) {
            return PostgresSchema.PostgresDataType.getRandomTypeExceptGeom();
        } else {
            return Randomly.fromList(columns).getType();
        }
    }

    private PostgresExpression generateComparison(int depth, PostgresSchema.PostgresDataType dataType) {
        PostgresExpression leftExpr = generateExpression(depth + 1, dataType);
        PostgresExpression rightExpr = generateExpression(depth + 1, dataType);
        return getComparison(leftExpr, rightExpr);
    }

    private PostgresExpression getComparison(PostgresExpression leftExpr, PostgresExpression rightExpr) {
        PostgresBinaryComparisonOperation op = new PostgresBinaryComparisonOperation(leftExpr, rightExpr,
                PostgresBinaryComparisonOperation.PostgresBinaryComparisonOperator.getRandom());
        if (PostgresProvider.generateOnlyKnown && op.getLeft().getExpressionType() == PostgresSchema.PostgresDataType.TEXT
                && op.getRight().getExpressionType() == PostgresSchema.PostgresDataType.TEXT) {
            return new PostgresCollate(op, "C");
        }
        return op;
    }

    private enum BooleanExpression {
        POSTFIX_OPERATOR, NOT, BINARY_LOGICAL_OPERATOR, BINARY_COMPARISON, FUNCTION, CAST, LIKE, BETWEEN, IN_OPERATION,
        SIMILAR_TO, POSIX_REGEX, BINARY_RANGE_COMPARISON;
    }

    private PostgresExpression generateBooleanExpression(int depth) {
        List<BooleanExpression> validOptions = new ArrayList<>(Arrays.asList(BooleanExpression.values()));
        validOptions.remove(BooleanExpression.BINARY_RANGE_COMPARISON);
        validOptions.remove(BooleanExpression.SIMILAR_TO);
        validOptions.remove(BooleanExpression.CAST);
        validOptions.remove(BooleanExpression.POSIX_REGEX);
        if (PostgresProvider.generateOnlyKnown) {
            validOptions.remove(BooleanExpression.SIMILAR_TO);
            validOptions.remove(BooleanExpression.POSIX_REGEX);
//            validOptions.remove(BooleanExpression.BINARY_RANGE_COMPARISON);
        }
        BooleanExpression option = Randomly.fromList(validOptions);
        switch (option) {
            case POSTFIX_OPERATOR:
                PostgresPostfixOperation.PostfixOperator random = PostgresPostfixOperation.PostfixOperator.getRandom();
                return PostgresPostfixOperation
                        .create(generateExpression(depth + 1, Randomly.fromOptions(random.getInputDataTypes())), random);
            case IN_OPERATION:
                return inOperation(depth + 1);
            case NOT:
                return new PostgresPrefixOperation(generateExpression(depth + 1, PostgresSchema.PostgresDataType.BOOLEAN),
                        PostgresPrefixOperation.PrefixOperator.NOT);
            case BINARY_LOGICAL_OPERATOR:
                PostgresExpression first = generateExpression(depth + 1, PostgresSchema.PostgresDataType.BOOLEAN);
                int nr = Randomly.smallNumber() + 1;
                for (int i = 0; i < nr; i++) {
                    first = new PostgresBinaryLogicalOperation(first,
                            generateExpression(depth + 1, PostgresSchema.PostgresDataType.BOOLEAN), PostgresBinaryLogicalOperation.BinaryLogicalOperator.getRandom());
                }
                return first;
            case BINARY_COMPARISON:
                PostgresSchema.PostgresDataType dataType = getMeaningfulType();
                return generateComparison(depth, dataType);

            case FUNCTION:
                return generateFunction(depth + 1, PostgresSchema.PostgresDataType.BOOLEAN);
            case LIKE:
                return new PostgresLikeOperation(generateExpression(depth + 1, PostgresSchema.PostgresDataType.TEXT),
                        generateExpression(depth + 1, PostgresSchema.PostgresDataType.TEXT));
            case BETWEEN:
                PostgresSchema.PostgresDataType type = getMeaningfulType();
                return new PostgresBetweenOperation(generateExpression(depth + 1, type),
                        generateExpression(depth + 1, type), generateExpression(depth + 1, type), Randomly.getBoolean());
            default:
                throw new AssertionError();
        }
    }

    private PostgresExpression createColumnOfType(PostgresSchema.PostgresDataType type) {
        List<PostgresSchema.PostgresColumn> columns = filterColumns(type);
        PostgresSchema.PostgresColumn column = Randomly.fromList(columns);
        PostgresConstant value = rw == null ? null : rw.getValues().get(column);
        return PostgresColumnValue.create(column, value);
    }

    final List<PostgresSchema.PostgresColumn> filterColumns(PostgresSchema.PostgresDataType type) {
        if (columns == null) {
            return Collections.emptyList();
        } else {
            return columns.stream().filter(c -> c.getType() == type).collect(Collectors.toList());
        }
    }


    @Override
    public PostgresExpression generateBooleanSpatialExpression() {
        return generateSpatialBooleanExpression(0);
    }


    @Override
    public PostgresSelect generateSelect() {
        return new PostgresSelect();
    }

    @Override
    public List<PostgresJoin> getRandomJoinClauses() {
        List<PostgresJoin> joinStatements = new ArrayList<>();
        if (targetTables.size() > 1 && Randomly.getBoolean()) {
            PostgresExpression joinClause = generateExpression(PostgresSchema.PostgresDataType.BOOLEAN);
            PostgresSchema.PostgresTable table = Randomly.fromList(targetTables);
            PostgresJoin.PostgresJoinType options = PostgresJoin.PostgresJoinType.getRandom();
            PostgresJoin j = new PostgresJoin(new PostgresSelect.PostgresFromTable(table, false), joinClause, options);
            joinStatements.add(j);

            return joinStatements;
        }
        return joinStatements;
    }

    @Override
    public List<PostgresExpression> getTableRefs() {
        List<PostgresExpression> fromList = new ArrayList<>();

        for (PostgresSchema.PostgresTable t : targetTables) {
            fromList.add(new PostgresSelect.PostgresFromTable(t, false));
        }
        return fromList;
    }

    @Override
    public List<PostgresExpression> generateSpatialFetchColumns(boolean shouldCreateDummy) {
        if (shouldCreateDummy && Randomly.getBooleanWithRatherLowProbability()) {
            return List.of(new PostgresColumnValue(PostgresSchema.PostgresColumn.createDummy("*"), null));
        }
        allowAggregateFunctions = true;
        List<PostgresExpression> fetchColumns = new ArrayList<>();
        List<PostgresSchema.PostgresColumn> targetColumns = columns.stream()
                .filter(i -> i.getType() == PostgresSchema.PostgresDataType.GEOMETRY)
                .collect(Collectors.toList());
//        PostgresExpression expression = generateGeomExpression(2);

        for (PostgresSchema.PostgresColumn c : targetColumns) {
            fetchColumns.add(new PostgresColumnValue(c, null));
        }
        allowAggregateFunctions = false;
        return fetchColumns;
    }

    @Override
    public List<PostgresExpression> generateOrderBys() {
        return List.of();
    }

    @Override
    public PostgresExpression generatePredicate() {
        return null;
    }

    @Override
    public PostgresExpression negatePredicate(PostgresExpression predicate) {
        return null;
    }

    @Override
    public PostgresExpression isNull(PostgresExpression expr) {
        return null;
    }

}