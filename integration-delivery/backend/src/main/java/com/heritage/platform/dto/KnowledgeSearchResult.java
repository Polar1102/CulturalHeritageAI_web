package com.heritage.platform.dto;

import java.util.List;

public record KnowledgeSearchResult(
    String entityType,
    Long entityId,
    String name,
    String category,
    String description,
    String culturalMeaning,
    List<String> tags,
    float score
) {
}
