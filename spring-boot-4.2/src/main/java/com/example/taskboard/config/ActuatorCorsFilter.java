package com.example.taskboard.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Gives the Actuator endpoints the CORS headers that {@link CorsConfig} cannot.
 *
 * <p>{@code CorsConfig} configures CORS on the MVC request mappings, and Actuator answers on
 * its own handler mapping, which never sees that configuration. The browser suite at
 * https://vazquezulloa.com/tester therefore gets the headers on {@code /api/hello} but not on
 * {@code /actuator/health}, and reports the health test as "Failed to fetch".
 *
 * <p>The private-network flag matters as much as the origin: the page is public HTTPS calling
 * localhost, so Chrome preflights with {@code Access-Control-Request-Private-Network} and drops
 * the response unless it answers with {@code Access-Control-Allow-Private-Network}.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ActuatorCorsFilter extends OncePerRequestFilter {

    private static final String ACTUATOR_PREFIX = "/actuator/";
    private static final String ALLOWED_METHODS = "GET, POST, PUT, PATCH, DELETE, OPTIONS";
    private static final String EXPOSED_HEADERS = "Location, X-Auth-Token";
    private static final String PRIVATE_NETWORK = "Access-Control-Allow-Private-Network";

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(ACTUATOR_PREFIX);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        String origin = request.getHeader(HttpHeaders.ORIGIN);
        if (origin == null || !CorsConfig.ALLOWED_ORIGINS.contains(origin)) {
            chain.doFilter(request, response);
            return;
        }

        response.setHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, origin);
        response.addHeader(HttpHeaders.VARY, HttpHeaders.ORIGIN);
        response.setHeader(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS, EXPOSED_HEADERS);
        if ("true".equalsIgnoreCase(request.getHeader("Access-Control-Request-Private-Network"))) {
            response.setHeader(PRIVATE_NETWORK, "true");
        }

        // Answer the preflight here: the endpoint handler would otherwise leave it without the
        // method and header echoes the browser needs before it sends the real request.
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            response.setHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, ALLOWED_METHODS);
            String requestedHeaders = request.getHeader(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS);
            if (requestedHeaders != null && !requestedHeaders.isBlank()) {
                response.setHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS, requestedHeaders);
            }
            response.setStatus(HttpServletResponse.SC_OK);
            return;
        }

        chain.doFilter(request, response);
    }
}
