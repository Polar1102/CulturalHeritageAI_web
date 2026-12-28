package com.heritage.platform.controller;

import com.heritage.platform.service.StatisticsService;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/statistics")
public class StatisticsController {

  private final StatisticsService statisticsService;

  public StatisticsController(StatisticsService statisticsService) {
    this.statisticsService = statisticsService;
  }

  @GetMapping("/taxonomy-public-work-counts")
  public List<Map<String, Object>> publicWorkCountsByTaxonomy() {
    return statisticsService.publicWorkCountsByTaxonomy();
  }
}
