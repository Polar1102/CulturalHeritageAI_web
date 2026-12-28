import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import org.neo4j.configuration.GraphDatabaseSettings;
import org.neo4j.configuration.connectors.BoltConnector;
import org.neo4j.configuration.helpers.SocketAddress;
import org.neo4j.harness.Neo4jBuilders;

public final class LocalGraph {
  private static final List<String> TABLES = List.of(
      "works", "taxonomy", "artisans", "kilns", "culture_concepts", "embroidery_types",
      "stitches", "facepaint_patterns", "colors", "work_taxonomy", "work_artisans",
      "work_kilns", "taxonomy_concepts", "taxonomy_similarity", "work_stitches",
      "work_facepaint", "work_colors", "work_influences");

  public static void main(String[] args) throws Exception {
    Path root = Path.of(System.getenv("HERITAGE_GRAPH_HOME")).toAbsolutePath();
    Path csv = Files.createDirectories(root.resolve("import"));
    exportCsv(csv);
    String cypher = Files.readString(Path.of(System.getenv("HERITAGE_GRAPH_IMPORT"))).replaceAll("(?m)^//.*$", "");
    try (var neo4j = Neo4jBuilders.newInProcessBuilder(root)
        .withDisabledServer()
        .withConfig(GraphDatabaseSettings.load_csv_file_url_root, csv)
        .withConfig(BoltConnector.enabled, true)
        .withConfig(BoltConnector.listen_address, new SocketAddress("127.0.0.1", Integer.parseInt(System.getenv("HERITAGE_GRAPH_BOLT_PORT"))))
        .withConfig(BoltConnector.advertised_address, new SocketAddress("127.0.0.1", Integer.parseInt(System.getenv("HERITAGE_GRAPH_BOLT_PORT"))))
        .withConfig(GraphDatabaseSettings.pagecache_memory, 64L * 1024 * 1024)
        .build()) {
      var db = neo4j.defaultDatabaseService();
      for (String query : cypher.split(";")) {
        if (!query.isBlank()) db.executeTransactionally(query);
      }
      db.executeTransactionally("MATCH (n) RETURN count(n) AS nodes", java.util.Map.of(),
          result -> { System.out.println("Nodes: " + result.next().get("nodes")); return null; });
      db.executeTransactionally("MATCH ()-[r]->() RETURN count(r) AS relationships", java.util.Map.of(),
          result -> { System.out.println("Relationships: " + result.next().get("relationships")); return null; });
      System.out.println("Neo4j ready: " + neo4j.boltURI());
      new CountDownLatch(1).await();
    }
  }

  private static void exportCsv(Path directory) throws Exception {
    try (var connection = DriverManager.getConnection(
        "jdbc:mysql://127.0.0.1:13307/heritage_demo?serverTimezone=Asia/Shanghai", "root",
        System.getenv("MYSQL_PASSWORD"));
        var statement = connection.createStatement()) {
      for (String table : TABLES) {
        String fields = table.equals("works")
            ? "work_id,title,category,image_path,description,CAST(is_public AS UNSIGNED) AS is_public" : "*";
        try (var rows = statement.executeQuery("SELECT " + fields + " FROM " + table);
             var writer = Files.newBufferedWriter(directory.resolve(table + ".csv"), StandardCharsets.UTF_8)) {
          var columns = rows.getMetaData();
          for (int column = 1; column <= columns.getColumnCount(); column++) {
            if (column > 1) writer.write(',');
            writer.write(columns.getColumnLabel(column));
          }
          writer.newLine();
          while (rows.next()) {
            for (int column = 1; column <= columns.getColumnCount(); column++) {
              if (column > 1) writer.write(',');
              String value = rows.getString(column);
              if (value != null) writer.write("\"" + value.replace("\"", "\"\"") + "\"");
            }
            writer.newLine();
          }
        }
      }
    }
  }
}
