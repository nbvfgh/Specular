package specular.common.gen;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Envelope;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.triangulate.VoronoiDiagramBuilder;

public class RandomPolygonBuilder {
    private final GeometryFactory geometryFactory = new GeometryFactory();

    /**
     * 生成指定参数的随机多边形
     * @param bounds 生成范围
     * @param vertexCount 期望顶点数
     * @param precision 坐标精度（小数位数）
     * @return 生成的多边形
     */
    public Geometry generatePolygon(Envelope bounds, int vertexCount, int precision) {
        // 调整站点数量以控制最终多边形复杂度
        int siteCount = Math.max(vertexCount * 2, 20);

        // 生成随机点
        Geometry sites = generateRandomPoints(bounds, siteCount, precision);

        // 构建Voronoi图
        Geometry voronoi = buildVoronoiDiagram(sites, bounds, precision);

        // 精确选择指定数量的区域
        Geometry selectedCells = selectExactCount(voronoi, vertexCount);

        // 合并为单个多边形
        Geometry result = selectedCells.union();

        return result;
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

    private Geometry buildVoronoiDiagram(Geometry sites, Envelope bounds, int precision) {
        VoronoiDiagramBuilder builder = new VoronoiDiagramBuilder();
        builder.setSites(sites);
        builder.setClipEnvelope(bounds);
        // 使用更严格的容差值
        builder.setTolerance(Math.pow(10, -(precision + 2)));
        Geometry diagram = builder.getDiagram(sites.getFactory());

        // 对生成的几何图形进行精度处理
        return fixGeometryPrecision(diagram, precision);
    }

    private Geometry fixGeometryPrecision(Geometry geometry, int precision) {
        // 遍历所有坐标并应用精度修正
        Coordinate[] coordinates = geometry.getCoordinates();
        for (Coordinate coordinate : coordinates) {
            coordinate.x = roundToPrecision(coordinate.x, precision);
            coordinate.y = roundToPrecision(coordinate.y, precision);
        }
        return geometry;
    }



    private Geometry selectExactCount(Geometry geometries, int targetCount) {
        List<Geometry> allGeoms = new ArrayList<>();
        for (int i = 0; i < geometries.getNumGeometries(); i++) {
            allGeoms.add(geometries.getGeometryN(i));
        }

        // 如果区域数少于目标数，返回全部
        if (allGeoms.size() <= targetCount) {
            return geometryFactory.buildGeometry(allGeoms);
        }

        // 随机选择指定数量
        Collections.shuffle(allGeoms);
        List<Geometry> selected = allGeoms.subList(0, targetCount);
        return geometryFactory.buildGeometry(selected);
    }

    private double randomInRange(double min, double max, int precision) {
        double value = min + Math.random() * (max - min);
        return roundToPrecision(value, precision);
    }

    private double roundToPrecision(double value, int precision) {
        double scale = Math.pow(10, precision);
        return Math.round(value * scale) / scale;
    }
}
