package com.heritage.platform.config;

import com.heritage.platform.service.WorkService;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import javax.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;
import org.springframework.web.servlet.resource.ResourceResolverChain;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

  private final RateLimitInterceptor rateLimitInterceptor;
  private final WorkService workService;
  private final String uploadDir;

  public WebMvcConfig(RateLimitInterceptor rateLimitInterceptor,
                      WorkService workService,
                      @Value("${file.upload-dir:./uploads}") String uploadDir) {
    this.rateLimitInterceptor = rateLimitInterceptor;
    this.workService = workService;
    this.uploadDir = uploadDir;
  }

  @Override
  public void addInterceptors(InterceptorRegistry registry) {
    registry.addInterceptor(new ApiRequestLoggingInterceptor())
        .addPathPatterns("/api/**");
    // 限流拦截器应用于 API 路径
    registry.addInterceptor(rateLimitInterceptor)
        .addPathPatterns("/api/**");
  }

  @Override
  public void addResourceHandlers(ResourceHandlerRegistry registry) {
    // 让上传文件可通过 /uploads/xxx 直接访问
    Path absolutePath = Paths.get(uploadDir).toAbsolutePath().normalize();
    String resourceLocation = absolutePath.toUri().toString();
    registry.addResourceHandler("/uploads/**")
        .addResourceLocations(resourceLocation.endsWith("/") ? resourceLocation : resourceLocation + "/")
        .setCacheControl(CacheControl.noStore())
        .resourceChain(false)
        .addResolver(new PathResourceResolver() {
          @Override
          protected Resource resolveResourceInternal(HttpServletRequest request, String requestPath,
                                                     List<? extends Resource> locations,
                                                     ResourceResolverChain chain) {
            Resource resource = super.resolveResourceInternal(request, requestPath, locations, chain);
            if (resource == null) {
              return null;
            }
            try {
              Path filePath = resource.getFile().toPath().toAbsolutePath().normalize();
              String uploadPath = "/uploads/" + absolutePath.relativize(filePath).toString().replace('\\', '/');
              return workService.isUploadVisible(uploadPath) ? resource : null;
            } catch (IOException ex) {
              return null;
            }
          }
        });
  }
}
