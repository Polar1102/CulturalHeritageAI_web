package com.heritage.platform.service;

import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class StatisticsService {

  private final JdbcTemplate jdbcTemplate;

  public StatisticsService(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public List<Map<String, Object>> publicWorkCountsByTaxonomy() {
    return jdbcTemplate.queryForList("""
        SELECT
          t.category,
          t.tax_id,
          t.name,
          t.level,
          COUNT(DISTINCT w.work_id) AS public_work_count
        FROM taxonomy t
        LEFT JOIN work_taxonomy wt ON wt.tax_id = t.tax_id
        LEFT JOIN works w ON w.work_id = wt.work_id AND w.is_public = TRUE
        GROUP BY t.category, t.tax_id, t.name, t.level
        ORDER BY t.category, t.level, public_work_count DESC, t.name
        """);
  }
}
