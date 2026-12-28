package com.heritage.platform.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.HttpClientErrorException;

@Service
public class AiModelService {

  private static final Logger log = LoggerFactory.getLogger(AiModelService.class);

  private final RestTemplate restTemplate;
  private final ObjectMapper objectMapper;
  private final String predictUrl;
  private final String serviceToken;
  private final FileStorageService fileStorage;

  public record Candidate(String path, double confidence) {}

  public record Prediction(String category, List<Candidate> results, String scoreType) {}

  public AiModelService(
      @Value("${ai.model.base-url}") String baseUrl,
      @Value("${ai.model.predict-endpoint}") String endpoint,
      @Value("${ai.model.timeout:90000}") int timeout,
      @Value("${ai.model.service-token:}") String serviceToken,
      ObjectMapper objectMapper,
      FileStorageService fileStorage) {
    var factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout(Math.min(timeout, 3000));
    factory.setReadTimeout(timeout);
    this.restTemplate = new RestTemplate(factory);
    this.objectMapper = objectMapper;
    this.predictUrl = baseUrl.replaceAll("/+$", "") + endpoint;
    this.serviceToken = serviceToken;
    this.fileStorage = fileStorage;
  }

  /**
   * 调用 AI 模型识别图片，返回 Top-3 分类结果。
   */
  public Prediction predict(String imageUrl, String category) {
    var file = fileStorage.getRecognitionImage(imageUrl);
    String modelCategory = switch (category == null ? "" : category.strip()) {
      case "", "auto" -> null;
      case "porcelain", "ceramic", "瓷器" -> "瓷器";
      case "embroidery", "刺绣" -> "刺绣";
      case "facepaint", "face", "脸谱" -> "脸谱";
      default -> throw new IllegalArgumentException("不支持该识读品类。");
    };
    try {
      var headers = new HttpHeaders();
      headers.setContentType(MediaType.MULTIPART_FORM_DATA);
      if (!serviceToken.isBlank()) headers.set("X-Service-Token", serviceToken);
      var form = new LinkedMultiValueMap<String, Object>();
      form.add("file", file);
      if (modelCategory != null) form.add("category", modelCategory);
      byte[] json = restTemplate.postForObject(predictUrl, new HttpEntity<>(form, headers), byte[].class);
      JsonNode root = objectMapper.readTree(json);
      JsonNode resultsNode = root.path("results");
      String detectedCategory = root.path("category").asText();
      String scoreType = root.path("score_type").asText();
      if (!resultsNode.isArray() || resultsNode.size() > 3
          || !"uncalibrated_estimate".equals(scoreType)) return unavailable();
      if ("未知".equals(detectedCategory)) {
        return resultsNode.isEmpty() ? new Prediction(detectedCategory, List.of(), scoreType) : unavailable();
      }
      if (!Set.of("瓷器", "刺绣", "脸谱").contains(detectedCategory)
          || (modelCategory != null && !modelCategory.equals(detectedCategory))) return unavailable();
      int attributeCount = switch (detectedCategory) {
        case "瓷器" -> 5;
        case "刺绣" -> 4;
        default -> 3;
      };
      List<Candidate> results = new ArrayList<>();
      for (JsonNode candidate : resultsNode) {
        JsonNode path = candidate.path("path");
        JsonNode score = candidate.path("confidence");
        if (!path.isTextual() || !score.isNumber()) return unavailable();
        double confidence = score.asDouble();
        String[] parts = path.asText().split("/", -1);
        if (parts.length != attributeCount || java.util.Arrays.stream(parts).anyMatch(String::isBlank)
            || !Double.isFinite(confidence) || confidence < 0 || confidence > 1) return unavailable();
        results.add(new Candidate(path.asText(), confidence));
      }
      results.sort(java.util.Comparator.comparingDouble(Candidate::confidence).reversed());
      return results.isEmpty() ? unavailable() : new Prediction(detectedCategory, results, scoreType);
    } catch (HttpClientErrorException error) {
      if (error.getRawStatusCode() == 413) throw new IllegalArgumentException("识读图片不能超过 8 MB。");
      if (error.getRawStatusCode() == 422) {
        throw new IllegalArgumentException("图片无法识读。请使用短边至少 32 像素、总像素不超过 2000 万的 JPG、PNG 或 WebP 图片。");
      }
      log.warn("Recognition service returned HTTP {}", error.getRawStatusCode());
      return unavailable();
    } catch (Exception e) {
      log.warn("Recognition service request failed: {}", e.getClass().getSimpleName());
      return unavailable();
    }
  }

  private Prediction unavailable() {
    return new Prediction("", List.of(new Candidate("AI服务不可用", 0.0)), "");
  }
}
