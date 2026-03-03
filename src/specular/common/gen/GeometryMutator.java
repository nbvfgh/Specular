package specular.common.gen;

import org.locationtech.jts.geom.*;
import org.locationtech.jts.geom.util.AffineTransformation;
import specular.Randomly;

import java.util.ArrayList;
import java.util.List;


public class GeometryMutator {
    private final GeometryFactory geometryFactory;
    private final AffineTransformation affineTransformation;
    private final GeometryGenerator geometryGenerator;

    public GeometryMutator(GeometryGenerator geometryGenerator) {
        this.geometryFactory = new GeometryFactory();
        this.affineTransformation = new AffineTransformation();
        this.geometryGenerator = geometryGenerator;
    }
    public GeometryMutator() {
        this.geometryFactory = new GeometryFactory();
        this.affineTransformation = new AffineTransformation();
        this.geometryGenerator = new GeometryGenerator();
    }

    private Geometry roundCoordinates(Geometry geom, int decimals) {
        Coordinate[] coords = geom.getCoordinates();
        double scale = Math.pow(10, decimals);

        for (Coordinate coord : coords) {
            coord.x = Math.rint(coord.x * scale) / scale;
            coord.y = Math.rint(coord.y * scale) / scale;
            coord.z = Double.isNaN(coord.z) ? coord.z : Math.rint(coord.z * scale) / scale;
        }

        return geom.getFactory().createGeometry(geom);
    }

    public Geometry topologicalPreserveTransform(Geometry geometry) {
        affineTransformation.setToIdentity();
        if(Randomly.getBoolean()) {
            translate(Randomly.getNotCachedInteger(1, 20), Randomly.getNotCachedInteger(1, 20));
        }
        if(Randomly.getBoolean()){
            reflect(Randomly.getNotCachedInteger(1, 5), Randomly.getNotCachedInteger(1, 5));
        }
        if(Randomly.getBoolean()) {
            rotate(Randomly.getUncachedDouble(-Math.PI, Math.PI), Randomly.getNotCachedInteger(1, 20), Randomly.getNotCachedInteger(1, 20));
        }
        if(Randomly.getBoolean()) {
            scale(Randomly.getNotCachedInteger(1, 2), Randomly.getNotCachedInteger(1, 2));
        }
        if(Randomly.getBoolean()) {
            shear(Randomly.getNotCachedInteger(1, 2), Randomly.getNotCachedInteger(1, 2));
        }
        return roundCoordinates(affineTransformation.transform(geometry), GeometryGenerator.precisionScale);
    }

    // 平移
    private void translate(double x, double y) {
        affineTransformation.translate(x, y);
    }
    private void reflect(double x, double y) {
        affineTransformation.reflect(x, y);
    }
    // 旋转
    private void rotate(double angle, double x, double y) {
        affineTransformation.rotate(angle, x, y);
    }
    // 缩放
    private void scale(double x, double y) {
        affineTransformation.scale(x, y);
    }
    // 剪切
    private void shear(double x, double y) {
        affineTransformation.shear(x, y);
    }
    // 上面四个用来变异现有缓存中几何对象

    public Geometry spatialPreserveTransform(Geometry geometry) {
        // 坐标反转
        Geometry newGeometry = geometry.reverse();

        if(newGeometry instanceof Point) {
            return spatialPreserveTransform((Point) newGeometry);
        }
        if(newGeometry instanceof LineString) {
            return spatialPreserveTransform((LineString) newGeometry);
        }
        if(newGeometry instanceof Polygon) {
            return spatialPreserveTransform((Polygon) newGeometry);
        }
        if(newGeometry instanceof GeometryCollection) {
            return spatialPreserveTransform((GeometryCollection) newGeometry);
        }
        throw new IllegalArgumentException("Unsupported geometry type: " + newGeometry.getClass());
    }

    // 对于点， 变集合，在集合内塞空值；
    private Geometry spatialPreserveTransform(Point point) {
        List<Point> points = new ArrayList<>();
        points.add(point);
        if(Randomly.getBoolean()) {
            points.add(point);
        }
        points.add(geometryFactory.createPoint());
        Point[] newPoints = points.toArray(new Point[0]);
        if(Randomly.getBoolean()){
            return geometryFactory.createMultiPoint(newPoints);
        }else{
            return geometryFactory.createGeometryCollection(newPoints);
        }
    }

    // 对于线， 变集合，在集合内塞空值或在线上的点；多声明一两个在线上的点；
    private Geometry spatialPreserveTransform(LineString lineString) {
        LineString newLineString = lineString;
        if(Randomly.getBoolean() && lineString.getNumPoints() > 1) { // 插值法在一个线段上多声明一个点
            List<Coordinate> coordinates = new ArrayList<>(List.of(lineString.getCoordinates()));

            int start = Randomly.getNotCachedInteger(0, coordinates.size() - 1);

            Point point = geometryGenerator.generateRandomPointOnLineSegment(coordinates.get(start), coordinates.get(start + 1));
            coordinates.add(start + 1, point.getCoordinate());
            newLineString = geometryFactory.createLineString(coordinates.toArray(new Coordinate[0]));
            if(Randomly.getBoolean()) {// 直接退出
                return newLineString;
            }
        }

        List<LineString> lineStrings = new ArrayList<>();
        lineStrings.add(newLineString);
        lineStrings.add(geometryFactory.createLineString());

        if(Randomly.getBoolean()){ // 直接返回多线串
            LineString[] newLineStrings = lineStrings.toArray(new LineString[0]);
            return geometryFactory.createMultiLineString(newLineStrings);
        }else{ // 几何对象集合
            List<Geometry> geometries = generateGeometryListWithInteriorPoint(lineStrings);
            if(Randomly.getBoolean()) {
                geometries.add(geometryFactory.createPoint());
            }
            Geometry[] newGeometries = geometries.toArray(new Geometry[0]);
            return geometryFactory.createGeometryCollection(newGeometries);
        }
    }
    // 对于面， 变集合，在集合内塞控制或在面上的点或线；多声明一两个在边界线上的点；
    private Geometry spatialPreserveTransform(Polygon polygon) {
        Polygon newPolygon = polygon;
        if(Randomly.getBoolean() && polygon.getNumPoints() > 1) { // 插值法在一个线段上多声明一个点
            List<Coordinate> exteriorCoordinates = new ArrayList<>(List.of(polygon.getExteriorRing().getCoordinates()));
            int start = Randomly.getNotCachedInteger(0, exteriorCoordinates.size() - 1);
            Point point = geometryGenerator.generateRandomPointOnLineSegment(exteriorCoordinates.get(start), exteriorCoordinates.get(start + 1));
            exteriorCoordinates.add(start + 1, point.getCoordinate());
            LinearRing exteriorRing = geometryFactory.createLinearRing(exteriorCoordinates.toArray(new Coordinate[0]));

            newPolygon = geometryFactory.createPolygon(exteriorRing);
            if(Randomly.getBoolean()) {// 直接退出
                return newPolygon;
            }
        }

        List<Polygon> polygons = new ArrayList<>();
        polygons.add(newPolygon);
        polygons.add(geometryFactory.createPolygon());

        if(Randomly.getBoolean()){ // 直接返回多多边形
            Polygon[] newPolygons = polygons.toArray(new Polygon[0]);
            return geometryFactory.createMultiPolygon(newPolygons);
        }else{ // 几何对象集合
            List<Geometry> geometries = generateGeometryListWithInteriorPoint(polygons);
            if(Randomly.getBoolean()) {
                geometries.add(geometryFactory.createPoint());
            }
            Geometry[] newGeometries = geometries.toArray(new Geometry[0]);
            return geometryFactory.createGeometryCollection(newGeometries);
        }
    }
    // 对于集合类型，对每个集合内的对象变形
    private Geometry spatialPreserveTransform(GeometryCollection geometryCollection) {
        Geometry[] newGeometries = new Geometry[geometryCollection.getNumGeometries()];
        for (int i = 0; i < geometryCollection.getNumGeometries(); i++) {
            Geometry geometry = geometryCollection.getGeometryN(i);
            newGeometries[i] = spatialPreserveTransform(geometry);
        }
        return geometryFactory.createGeometryCollection(newGeometries);
    }

    private  <T extends Geometry> List<Geometry> generateGeometryListWithInteriorPoint(List<T> geometriesList) {
        List<Geometry> geometries = new ArrayList<>();
        for (T geom : geometriesList) {
            geometries.add(geom);
            if (Randomly.getBoolean()) {
                geometries.add(geom.getInteriorPoint());
            }
        }
        return geometries;
    }
}
