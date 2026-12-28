package com.heritage.platform.controller;

import com.heritage.platform.service.RecognitionHistoryService;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users/{userId}/recognition-history")
public class RecognitionHistoryController {

  private final RecognitionHistoryService recognitionHistoryService;

  public RecognitionHistoryController(RecognitionHistoryService recognitionHistoryService) {
    this.recognitionHistoryService = recognitionHistoryService;
  }

  @GetMapping
  public List<Map<String, Object>> historyForUser(@PathVariable Long userId) {
    return recognitionHistoryService.historyForUser(userId);
  }
}
