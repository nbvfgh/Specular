package specular.common.gen;

import org.locationtech.jts.geom.*;
import specular.Randomly;
import specular.postgres.PostgresSchema;

public class GeometryGenerator {
    private final GeometryFactory geometryFactory;
    private int maxNumOfPoints = 20;
    private int maxElementsOfCollection = 5;
    public static final int precisionScale = 1;
    private boolean allowEmpty = true;

//    private static int[] precisionMultiplier = {1, 10, 100, 1000, 10000, 100000, 1000000, 10000000, 100000000, 1000000000};
    public GeometryGenerator() {
        this.geometryFactory = new GeometryFactory();
    }

    public GeometryGenerator(int maxNumOfPoints, int maxElementsOfCollection, boolean allowEmpty) {
        this.geometryFactory = new GeometryFactory();
        this.maxNumOfPoints = maxNumOfPoints;
        this.maxElementsOfCollection = maxElementsOfCollection;
        this.allowEmpty = allowEmpty;
    }

    public Geometry generateRandomGeometry() {
        PostgresSchema.PostgresSpatialDataType postgresSpatialDataType = PostgresSchema.PostgresSpatialDataType.getRandomType();
        return generateRandomGeometryWithSpecifiedType(postgresSpatialDataType);
    }

    public Geometry generateRandomGeometryWithSpecifiedType(PostgresSchema.PostgresSpatialDataType spatialDataType) {
        switch (spatialDataType) {
            case POINT:
                return generateRandomPoint();
            case LINESTRING:
                return generateRandomLineString();
            case POLYGON:
                return generateRandomPolygon();
            case MULTI_POINT:
                return generateRandomMultiPoint();
            case MULTI_LINESTRING:
                return generateRandomMultiLinestring();
            case MULTI_POLYGON:
                return generateRandomMultiPolygon();
            case GEOMETRY_COLLECTION:
                return generateRandomGeometryCollection();
            default:
                throw new IllegalArgumentException("Unsupported geometry type");
        }
    }

    public Point generateRandomPointOnLineSegment(Coordinate startCoordinate, Coordinate endCoordinate) {
        // 随机生成 t，范围在 [0.1, 1) 之间
        double t = Randomly.getUncachedDouble(0.1, 1);
        t =  (double) Math.round(t * precisionScale) / precisionScale;

        // 计算线段上的随机点 P(x, y)
        double x = startCoordinate.x + t * (endCoordinate.x - startCoordinate.x);
        double y = startCoordinate.y + t * (endCoordinate.y - startCoordinate.y);
        // 返回随机点的坐标
        return geometryFactory.createPoint(new Coordinate(x, y));
    }

    // 生成随机点
    private Point generateRandomPoint() {
        if(allowEmpty && Randomly.getBooleanWithSmallProbability()){
            return geometryFactory.createPoint(); // 返回空
        }
        double x = randomCoordinate();
        double y = randomCoordinate();
        return geometryFactory.createPoint(new Coordinate(x, y));
    }

    // 生成随机点集合
    private MultiPoint generateRandomMultiPoint() {
        int numElement = Randomly.getNotCachedInteger(1, maxElementsOfCollection + 1);
        Point[] points = new Point[numElement];
        for (int i = 0; i < numElement; i++) {
            points[i] = generateRandomPoint();
        }
        return geometryFactory.createMultiPoint(points);
    }

    // 生成随机线串
    private LineString generateRandomLineString() {
        if(allowEmpty && Randomly.getBooleanWithSmallProbability()){
            return geometryFactory.createLineString(); // 返回空
        }
        int numPoints = Randomly.getNotCachedInteger(2, maxNumOfPoints); // 至少两个点
        Coordinate[] coordinates = new Coordinate[numPoints];
        coordinates = getRandomCoordinates(coordinates, coordinates.length);

        LineString geometry = ensureValidGeometry(geometryFactory.createLineString(coordinates));
        if(geometry != null) {
            return geometry;
        }else{
            return geometryFactory.createLineString();
        }
    }

    // 生成随机闭合线串
    private LinearRing generateRandomLinearRing() {
        if(allowEmpty && Randomly.getBooleanWithSmallProbability()){
            return geometryFactory.createLinearRing(); // 返回空
        }
        int numPoints = Randomly.getNotCachedInteger(4, maxNumOfPoints + 1); // 至少四个点
        Coordinate[] coordinates = new Coordinate[numPoints + 1];
        coordinates = getRandomCoordinates(coordinates, numPoints);
        coordinates[numPoints] = coordinates[0];

        LinearRing geometry = ensureValidGeometry(geometryFactory.createLinearRing(coordinates));
        if(geometry != null && geometry.isClosed()) {
            return geometry;
        }else{
            return geometryFactory.createLinearRing();
        }
    }

    // 生成随机线串集合
    private MultiLineString generateRandomMultiLinestring() {
        int numElement = Randomly.getNotCachedInteger(1, maxElementsOfCollection + 1);
        LineString[] lineStrings = new LineString[numElement];
        for (int i = 0; i < numElement; i++) {
            lineStrings[i] = generateRandomLineString();
        }
        return geometryFactory.createMultiLineString(lineStrings);
    }

    // 生成随机多边形
    private Polygon generateRandomPolygon() {
        if(allowEmpty && Randomly.getBooleanWithSmallProbability()){
            return geometryFactory.createPolygon(); // 返回空
        }
        LinearRing ring = generateRandomLinearRing();

        while(ring.isEmpty()){
            ring = generateRandomLinearRing();
        }

        Polygon polygon = ensureValidGeometry(geometryFactory.createPolygon(ring));

        if(Randomly.getBooleanWithSmallProbability()) { // 小概率创建孔
            Geometry small = generateRandomSmallerPolygonWithBuffer(polygon);
            if(small.isEmpty()){
                return ensureValidGeometry(geometryFactory.createPolygon(ring));
            }
            if(small.isValid() && small.coveredBy(polygon)) {
                if(small instanceof MultiPolygon){
                    LinearRing[] holes = new LinearRing[small.getNumGeometries()];
                    for(int i = 0; i < small.getNumGeometries(); i++){
                        holes[i] = ((Polygon) small.getGeometryN(i)).getExteriorRing();
                    }
                    return ensureValidGeometry(geometryFactory.createPolygon(ring, holes));
                }
                return ensureValidGeometry(geometryFactory.createPolygon(ring, new LinearRing[]{((Polygon) small).getExteriorRing()}));
            }else{
                throw new AssertionError("polygon:" + polygon.toText() + ", generate a buffer that is not expected, buffer:" + small.toText() + "ring:" + ring.toText());
            }
        }
        return polygon;
    }

    private Geometry generateRandomSmallerPolygonWithBuffer(Polygon polygon){
        double distance = -8, maxTry = 5;
        Geometry smaller = polygon.buffer(distance);
        while(smaller.isEmpty() && --maxTry > 0){
            distance /= 2;
            smaller = polygon.buffer(distance);
        }
        return smaller;
    }

    // 生成随机多边形集合
    private MultiPolygon generateRandomMultiPolygon() {
        int numElement = Randomly.getNotCachedInteger(1, maxElementsOfCollection + 1);
        Polygon[] polygons = new Polygon[numElement];
        for (int i = 0; i < numElement; i++) {
            polygons[i] = generateRandomPolygon();
        }
        return geometryFactory.createMultiPolygon(polygons);
    }

    // 生成随机泛型集合
    private GeometryCollection generateRandomGeometryCollection() {
        int numElement = Randomly.getNotCachedInteger(1, maxElementsOfCollection + 1);
        Geometry[] geometries = new Geometry[numElement];
        for (int i = 0; i < numElement; i++) {
            geometries[i] = generateRandomGeometry();
        }
        return geometryFactory.createGeometryCollection(geometries);
    }

    @SuppressWarnings("unchecked")
    // 确保有效性
    public <T extends Geometry> T ensureValidGeometry(T geometry) {
//        String type = geometry.getGeometryType();
//        if (!geometry.isValid()) {
//            Geometry fixed = GeometryFixer.fix(geometry);
//            for (int i = 0; i < fixed.getNumGeometries(); i++) {
//                if (fixed.getGeometryN(i).getGeometryType().equals(type)) {
//                    return (T) fixed.getGeometryN(i);
//                }
//            }
//        }
        return geometry;
    }

    private double randomCoordinate() {
        double value = Randomly.getUncachedDouble(-100, 100);

        return (double) Math.round(value * precisionScale) / precisionScale;
    }

    public Coordinate[] getRandomCoordinates(Coordinate[] coordinates, int num) {
        for (int i = 0; i < num; i++) {
            coordinates[i] = new Coordinate(randomCoordinate(), randomCoordinate());
        }
        return coordinates;
    }

    /**
     * 生成由随机点构成的有效环，然后直接构成多边形
     * @return 有效的多边形
     */
    public Polygon generatePolygonFromRandomRing() {
        final int MAX_ATTEMPTS = 100000; // 最大尝试次数
        int attempts = 0;

        while (attempts < MAX_ATTEMPTS) {

            int numPoints = Randomly.getNotCachedInteger(4, maxNumOfPoints + 1); // 至少四个点
            Coordinate[] coordinates = new Coordinate[numPoints + 1];
            coordinates = getRandomCoordinates(coordinates, numPoints);
            coordinates[numPoints] = coordinates[0];

            LinearRing ring = ensureValidGeometry(geometryFactory.createLinearRing(coordinates));

            // 创建多边形
            Polygon polygon = geometryFactory.createPolygon(ring);

            // 检查多边形是否有效
            if (polygon.isValid()) {
                return polygon;
            }

            attempts++;
        }

        // 如果达到最大尝试次数仍未找到有效多边形，则返回一个简单的有效多边形
        Coordinate[] coords = new Coordinate[] {
            new Coordinate(0, 0),
            new Coordinate(0, 1),
            new Coordinate(1, 1),
            new Coordinate(1, 0),
            new Coordinate(0, 0)
        };
        LinearRing ring = geometryFactory.createLinearRing(coords);
        return geometryFactory.createPolygon(ring);
    }

    /**
     * 测试生成有效多边形所需时间的主方法
     */
    public static void main(String[] args) {
        GeometryGenerator generator = new GeometryGenerator();

        System.out.println("开始测试生成有效多边形所需时间...");

        long startTime = System.currentTimeMillis();
        Polygon polygon = generator.generatePolygonFromRandomRing();
        long endTime = System.currentTimeMillis();

        System.out.println("生成的有效多边形: " + polygon.toText());
        System.out.println("多边形是否有效: " + polygon.isValid());
        System.out.println("生成耗时: " + (endTime - startTime) + " 毫秒");

        // 多次测试以获取平均时间
        int testCount = 100;
        long totalTime = 0;
        int validCount = 0;

        System.out.println("\n进行 " + testCount + " 次测试以计算平均时间:");
        for (int i = 0; i < testCount; i++) {
            startTime = System.currentTimeMillis();
            Polygon p = generator.generatePolygonFromRandomRing();
            endTime = System.currentTimeMillis();

            if (p.isValid()) {
                validCount++;
            }

            totalTime += (endTime - startTime);
        }

        System.out.println("成功生成有效多边形次数: " + validCount + "/" + testCount);
        System.out.println("平均每个多边形生成时间: " + (totalTime / (double) testCount) + " 毫秒");
    }
}

