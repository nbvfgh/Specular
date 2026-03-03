package specular.dbms;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.junit.jupiter.api.Test;
import specular.Main;

import java.sql.*;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class TestPostgres {
    @Test
    public void testPostgres() throws SQLException {
        String entryURL = "postgresql://127.0.0.1:5432/nyc";
        String username = "postgres";
        String password = "6234331";
        Connection con = DriverManager.getConnection("jdbc:" + entryURL, username, password);
        Statement stmt = con.createStatement();
        ResultSet rs = stmt.executeQuery("select f_table_name, f_geometry_column, type, st_geometrytype() from geometry_columns");
        ResultSetMetaData metaData = rs.getMetaData();
        JSONArray jsonArray = new JSONArray();
        int colCnt = metaData.getColumnCount();
        while (rs.next()) {
            JSONObject jsonObject = new JSONObject();
            for(int i=1;i<=colCnt;i++){
                jsonObject.put(metaData.getColumnName(i),rs.getObject(i));
            }
            jsonArray.add(jsonObject);
        }
        System.out.println(jsonArray);

    }

    @Test
    public void testSET() {
//        assumeTrue(TestConfig.isEnvironmentTrue(TestConfig.POSTGRES_ENV));
        assertEquals(0,
                Main.executeMain("--port","5432","--username", "postgres", "--password", "6234331", "--random-seed", "0", "--timeout-seconds", TestConfig.SECONDS,
                        "--num-threads", "1", "--num-queries", TestConfig.NUM_QUERIES, "postgres", "--test-collations",
                        "false"));
    }
}
