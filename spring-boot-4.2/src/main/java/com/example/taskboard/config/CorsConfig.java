package com.example.taskboard.config;

import java.util.List;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Allows the browser-side suite runner at https://vazquezulloa.com/tester
 * (and local tester SPA) to call this API on localhost.
 *
 * <p>{@code Access-Control-Expose-Headers} is what lets the page read a response header at
 * all. The suite captures the bearer token from {@code X-Auth-Token} and the new task's URL
 * from {@code Location}, and the browser hides both without this list.
 *
 * <p>This covers the MVC request mappings only; Actuator answers on its own handler mapping
 * and is handled by {@link ActuatorCorsFilter}, which shares {@link #ALLOWED_ORIGINS}.
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    /** Browser origins allowed to call this API: the hosted tester page and the local SPA. */
    static final List<String> ALLOWED_ORIGINS =
            List.of("https://vazquezulloa.com", "http://127.0.0.1:5181");

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins(ALLOWED_ORIGINS.toArray(String[]::new))
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .exposedHeaders("Location", "X-Auth-Token")
                // Chrome treats a public HTTPS page calling localhost as a private network
                // request and preflights it with Access-Control-Request-Private-Network.
                // Without this flag that preflight fails and the call never reaches the API.
                .allowPrivateNetwork(true);
    }
}
