package com.heritage.platform.dto;

import java.util.List;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;

public class CreateWorkWithTaxonomyRequest {

  private Long userId;

  @NotBlank
  private String title;

  @NotBlank
  private String category;

  @NotBlank
  private String imagePath;

  private String description;

  private Boolean isPublic = Boolean.TRUE;

  @NotEmpty
  private List<Long> taxonomyIds;

  private Long actorUserId;

  public Long getUserId() {
    return userId;
  }

  public void setUserId(Long userId) {
    this.userId = userId;
  }

  public String getTitle() {
    return title;
  }

  public void setTitle(String title) {
    this.title = title;
  }

  public String getCategory() {
    return category;
  }

  public void setCategory(String category) {
    this.category = category;
  }

  public String getImagePath() {
    return imagePath;
  }

  public void setImagePath(String imagePath) {
    this.imagePath = imagePath;
  }

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public Boolean getIsPublic() {
    return isPublic;
  }

  public void setIsPublic(Boolean isPublic) {
    this.isPublic = isPublic;
  }

  public List<Long> getTaxonomyIds() {
    return taxonomyIds;
  }

  public void setTaxonomyIds(List<Long> taxonomyIds) {
    this.taxonomyIds = taxonomyIds;
  }

  public Long getActorUserId() {
    return actorUserId;
  }

  public void setActorUserId(Long actorUserId) {
    this.actorUserId = actorUserId;
  }
}
