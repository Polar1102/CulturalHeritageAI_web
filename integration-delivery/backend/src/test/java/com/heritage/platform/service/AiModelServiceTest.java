package com.heritage.platform.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class AiModelServiceTest {
  @Test
  void forwardsImageAndParsesThreeCategories(@TempDir Path directory) throws Exception {
    Files.writeString(directory.resolve("test.png"), "test image bytes");
    var response = new AtomicReference<String>();
    var request = new AtomicReference<String>();
    var token = new AtomicReference<String>();
    var contentType = new AtomicReference<String>();
    var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/predict/file", exchange -> {
      try (exchange) {
        request.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
        token.set(exchange.getRequestHeaders().getFirst("X-Service-Token"));
        contentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
        byte[] json = response.get().getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(200, json.length);
        exchange.getResponseBody().write(json);
      }
    });
    server.start();
    try {
      String base = "http://127.0.0.1:" + server.getAddress().getPort();
      var fileStorage = new FileStorageService(directory.toString(), "png");
      var service = new AiModelService(base, "/predict/file", 2000, "local-test", new ObjectMapper(), fileStorage);
      for (String[] sample : List.of(
          new String[]{"porcelain", "瓷器", "未知/未知/青花/盘/花卉纹", "0.86"},
          new String[]{"embroidery", "刺绣", "未知/未知/花卉/瓶花", "0.72"},
          new String[]{"facepaint", "脸谱", "整脸/红色/关羽", "0.92"})) {
        response.set("""
            {"category":"%s","results":[{"path":"%s","confidence":%s}],"score_type":"uncalibrated_estimate"}
            """.formatted(sample[1], sample[2], sample[3]));
        var prediction = service.predict("/uploads/test.png", sample[0]);
        assertEquals(sample[1], prediction.category());
        assertEquals("uncalibrated_estimate", prediction.scoreType());
        assertEquals(List.of(new AiModelService.Candidate(sample[2], Double.parseDouble(sample[3]))),
            prediction.results());
        assertTrue(contentType.get().startsWith("multipart/form-data"));
        assertTrue(request.get().contains("name=\"file\"; filename=\"test.png\""));
        assertTrue(request.get().contains("test image bytes"));
        assertTrue(request.get().contains("name=\"category\""));
        assertTrue(request.get().contains(sample[1]));
        assertEquals("local-test", token.get());
      }
      response.set("""
          {"category":"未知","results":[],"score_type":"uncalibrated_estimate"}
          """);
      var unmatched = service.predict("/uploads/test.png", null);
      assertEquals("未知", unmatched.category());
      assertTrue(unmatched.results().isEmpty());
      assertFalse(request.get().contains("name=\"category\""));
      response.set("{\"unexpected\":true}");
      assertEquals("AI服务不可用", service.predict("/uploads/test.png", null).results().get(0).path());
      assertThrows(IllegalArgumentException.class, () -> service.predict("/uploads/../secret.png", null));
      assertThrows(IllegalArgumentException.class, () -> service.predict("https://example.com/test.png", null));
    } finally {
      server.stop(0);
    }
  }
}
