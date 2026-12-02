package org.example.guiwu.config;

import cn.hutool.core.text.AntPathMatcher;
import jakarta.servlet.DispatcherType;
import org.example.guiwu.util.JwtAuthticationFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private static final AntPathMatcher ANT_PATH_MATCHER = new AntPathMatcher();

    private static final String[] PUBLIC_PATHS = {
            "/",
            "/api/health",
            "/api/user/login",
            "/api/user/add"
    };

    public static boolean isPublicPath(String method, String requestUri) {
        if ("OPTIONS".equalsIgnoreCase(method)) {
            return true;
        }
        for (String publicPath : PUBLIC_PATHS) {
            if (ANT_PATH_MATCHER.match(publicPath, requestUri)) {
                return true;
            }
        }
        if ("GET".equalsIgnoreCase(method)) {
            // 游客可以浏览物品列表和详情，上传的图片也允许直接访问
            return ANT_PATH_MATCHER.match("/api/item/page", requestUri)
                    || ANT_PATH_MATCHER.match("/api/item/detail/**", requestUri)
                    || ANT_PATH_MATCHER.match("/uploads/**", requestUri);
        }
        return false;
    }

    @Bean
    public JwtAuthticationFilter jwtAuthticationFilter() {
        return new JwtAuthticationFilter();
    }

    /**
     * 防止 Spring Boot 把过滤器 Bean 再注册到 Servlet 容器，导致过滤器执行两次。
     */
    @Bean
    public FilterRegistrationBean<JwtAuthticationFilter> jwtFilterRegistration(
            JwtAuthticationFilter jwtAuthticationFilter) {
        FilterRegistrationBean<JwtAuthticationFilter> registration =
                new FilterRegistrationBean<>(jwtAuthticationFilter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(List.of("*"));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // 异步请求的二次回派不重新做鉴权，否则响应已提交后会报错
                        .dispatcherTypeMatchers(DispatcherType.ASYNC, DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(PUBLIC_PATHS).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/item/page").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/item/detail/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/uploads/**").permitAll()
                        .anyRequest().authenticated())
                .addFilterBefore(jwtAuthticationFilter(), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
