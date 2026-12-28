package com.heritage.platform.config;

import com.heritage.platform.security.JwtAuthenticationFilter;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

  private final JwtAuthenticationFilter jwtAuthenticationFilter;

  public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
    this.jwtAuthenticationFilter = jwtAuthenticationFilter;
  }

  @Bean
  public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    http
        .cors().configurationSource(corsConfigurationSource())
        .and()
        .csrf().disable()
        .sessionManagement()
        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
        .and()
        .authorizeHttpRequests(auth -> auth
            // 公开端点
            .antMatchers("/api/auth/**").permitAll()
            .antMatchers(HttpMethod.GET, "/api/works/public/page").permitAll()
            .antMatchers(HttpMethod.POST, "/api/users").hasRole("ADMIN")
            .antMatchers(HttpMethod.GET,
                "/login.html",
                "/login/**",
                "/api/works/public",
                "/api/works/{workId}/detail",
                "/api/works/{workId}/comments",
                "/api/comments/{commentId}/replies",
                "/api/statistics/**",
                "/api/graph/**",
                "/api/search/**",
                "/actuator/health",
                "/actuator/info",
                "/uploads/**"
            ).permitAll()
            .antMatchers(HttpMethod.HEAD, "/uploads/**").permitAll()
            // 需要登录
            .antMatchers(HttpMethod.GET,
                "/api/users/{id}/**",
                "/api/works/{workId}/like",
                "/api/works/{workId}/favorite"
            ).authenticated()
            .antMatchers(HttpMethod.POST,
                "/api/works/{workId}/like",
                "/api/works/{workId}/favorite",
                "/api/upload",
                "/api/recognition/upload"
            ).authenticated()
            // admin/editor 角色
            .antMatchers("/api/admin/**").hasAnyRole("ADMIN", "EXPERT")
            // 其余需要认证
            .anyRequest().authenticated()
        )
        .addFilterBefore(jwtAuthenticationFilter,
            UsernamePasswordAuthenticationFilter.class);

    return http.build();
  }

  @Bean
  public CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration config = new CorsConfiguration();
    config.setAllowedOriginPatterns(List.of("*"));
    config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
    config.setAllowedHeaders(List.of("*"));
    config.setAllowCredentials(true);

    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", config);
    return source;
  }
}
