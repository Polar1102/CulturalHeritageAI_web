package com.heritage.platform.search;

import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

@Document(indexName = "knowledge_index")
public class KnowledgeDocument {

  @Id
  private String id;

  @Field(name = "entity_type", type = FieldType.Keyword)
  private String entityType;

  @Field(name = "entity_id", type = FieldType.Long)
  private Long entityId;

  @Field(type = FieldType.Text)
  private String name;

  @Field(type = FieldType.Keyword)
  private String category;

  @Field(type = FieldType.Text)
  private String description;

  @Field(name = "cultural_meaning", type = FieldType.Text)
  private String culturalMeaning;

  @Field(type = FieldType.Keyword)
  private List<String> tags;

  @Field(name = "created_at", type = FieldType.Date,
      pattern = "yyyy-MM-dd HH:mm:ss")
  private String createdAt;

  public String getId() {
    return id;
  }

  public void setId(String id) {
    this.id = id;
  }

  public String getEntityType() {
    return entityType;
  }

  public void setEntityType(String entityType) {
    this.entityType = entityType;
  }

  public Long getEntityId() {
    return entityId;
  }

  public void setEntityId(Long entityId) {
    this.entityId = entityId;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getCategory() {
    return category;
  }

  public void setCategory(String category) {
    this.category = category;
  }

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public String getCulturalMeaning() {
    return culturalMeaning;
  }

  public void setCulturalMeaning(String culturalMeaning) {
    this.culturalMeaning = culturalMeaning;
  }

  public List<String> getTags() {
    return tags;
  }

  public void setTags(List<String> tags) {
    this.tags = tags;
  }

  public String getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(String createdAt) {
    this.createdAt = createdAt;
  }
}
