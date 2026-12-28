package com.heritage.platform.controller;

import com.heritage.platform.service.DataSyncService;
import java.util.Map;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class DataSyncController {

  private final DataSyncService dataSyncService;

  public DataSyncController(DataSyncService dataSyncService) {
    this.dataSyncService = dataSyncService;
  }

  /**
   * 将 MySQL 中 works / taxonomy / artisans / culture_concepts 数据
   * 全量同步到 Elasticsearch 的 knowledge_index。
   */
  @PostMapping("/sync-to-es")
  public Map<String, Object> syncAllToElasticsearch() {
    return dataSyncService.syncAll();
  }
}
