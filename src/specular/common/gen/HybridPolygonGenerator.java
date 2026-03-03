package specular.common.gen;

import org.locationtech.jts.algorithm.hull.ConcaveHull;
import org.locationtech.jts.geom.*;
import java.util.ArrayList;
import java.util.List;

public class HybridPolygonGenerator {
    private final GeometryFactory geometryFactory = new GeometryFactory();

    /**
     * 生成指定参数的随机多边形（凸包+凹包混合）
     * @param bounds 生成范围
     * @param vertexCount 期望顶点数
     * @param precision 坐标精度（小数位数）
     * @return 生成的多边形
     */
    public Geometry generatePolygon(Envelope bounds, int vertexCount, int precision, double param_pctconvex) {
        Geometry points = generateRandomPoints(bounds, vertexCount, precision);

        // 尝试计算凹包
        Geometry result = computeConcaveHull(points, param_pctconvex);

        // 如果凹包计算失败或结果不理想，回退到凸包
        if (result == null || !result.isValid()) {
            result = points.convexHull();
        }

        return result;
    }

    /**
     * 计算点集的凹包
     * @param points 输入点集
     * @param param_pctconvex 凹凸阈值（0-1之间）
     * @return 凹包多边形
     */
    private Geometry computeConcaveHull(Geometry points, double param_pctconvex) {
        try {
            ConcaveHull concaveHull = new ConcaveHull(points);
            concaveHull.setHolesAllowed(true);
            concaveHull.setMaximumEdgeLengthRatio(param_pctconvex);
            return concaveHull.getHull();
        } catch (Exception e) {
            return null;
        }
    }

    private Geometry generateRandomPoints(Envelope bounds, int count, int precision) {
        List<Coordinate> coordinates = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            double x = randomInRange(bounds.getMinX(), bounds.getMaxX(), precision);
            double y = randomInRange(bounds.getMinY(), bounds.getMaxY(), precision);
            coordinates.add(new Coordinate(x, y));
        }

        Coordinate[] coords = coordinates.toArray(new Coordinate[0]);
        return geometryFactory.createMultiPointFromCoords(coords);
    }

    private double randomInRange(double min, double max, int precision) {
        double value = min + Math.random() * (max - min);
        return roundToPrecision(value, precision);
    }

    private double roundToPrecision(double value, int precision) {
        double scale = Math.pow(10, precision);
        return Math.round(value * scale) / scale;
    }

    public static void main(String[] args) {
        HybridPolygonGenerator generator = new HybridPolygonGenerator();
        GeometryFactory geometryFactory1 = new GeometryFactory();
        Coordinate[] coords = new Coordinate[]{
                new Coordinate(0, 0),
                new Coordinate(2, 0),
                new Coordinate(2, 2),
                new Coordinate(0, 2),
                new Coordinate(1, 1)
        };
        System.out.println(generator.computeConcaveHull(geometryFactory1.createMultiPointFromCoords(coords), 0.9));
    }
}
