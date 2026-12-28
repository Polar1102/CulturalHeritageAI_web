package com.heritage.platform.controller;

import com.heritage.platform.service.CrudService;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class CrudController {

  private final CrudService crudService;

  public CrudController(CrudService crudService) {
    this.crudService = crudService;
  }

  @GetMapping("/{resource:users|works|taxonomy|recognition-tasks|comments|favorites|likes}")
  public List<Map<String, Object>> list(@PathVariable String resource) {
    return crudService.list(resource);
  }

  @GetMapping("/{resource:users|works|taxonomy|recognition-tasks|comments|favorites|likes}/{id}")
  public Map<String, Object> get(@PathVariable String resource, @PathVariable Long id) {
    return crudService.get(resource, id);
  }

  @PostMapping("/{resource:users|works|taxonomy|recognition-tasks|comments|favorites|likes}")
  public ResponseEntity<Map<String, Object>> create(
      @PathVariable String resource,
      @RequestBody Map<String, Object> payload) {
    return ResponseEntity.status(HttpStatus.CREATED).body(crudService.create(resource, payload));
  }

  @PutMapping("/{resource:users|works|taxonomy|recognition-tasks|comments|favorites|likes}/{id}")
  public Map<String, Object> update(
      @PathVariable String resource,
      @PathVariable Long id,
      @RequestBody Map<String, Object> payload) {
    return crudService.update(resource, id, payload);
  }

  @DeleteMapping("/{resource:users|works|taxonomy|recognition-tasks|comments|favorites|likes}/{id}")
  public Map<String, Object> delete(@PathVariable String resource, @PathVariable Long id) {
    return crudService.delete(resource, id);
  }
}
