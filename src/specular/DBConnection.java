package specular;

public interface DBConnection extends AutoCloseable {

    String getDatabaseVersion() throws Exception;
}
