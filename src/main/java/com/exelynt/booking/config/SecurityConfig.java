package com.exelynt.booking.config;

import com.exelynt.booking.security.JwtAuthenticationFilter;
import com.exelynt.booking.security.CustomUserDetailsService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Modern Spring Security configuration using SecurityFilterChain.
 * Does NOT extend the deprecated WebSecurityConfigurerAdapter.
 *
 * Design decisions:
 * - Stateless sessions (JWT-based, no server-side session)
 * - CSRF disabled (stateless REST API)
 * - Role-based access control enforced at the URL level
 * - JwtAuthenticationFilter runs before UsernamePasswordAuthenticationFilter
 * - Returns 401/403 JSON responses (no redirects)
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final CustomUserDetailsService userDetailsService;

    /** Swagger/OpenAPI endpoints that should be publicly accessible. */
    private static final String[] SWAGGER_PATHS = {
            "/swagger-ui.html",
            "/swagger-ui/**",
            "/api-docs",
            "/api-docs/**",
            "/v3/api-docs",
            "/v3/api-docs/**"
    };

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session ->
                    session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((request, response, authException) -> {
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType("application/json");
                    response.getWriter().write(
                            "{\"status\":401,\"error\":\"Unauthorized\"," +
                            "\"message\":\"Authentication is required\"}");
                })
                .accessDeniedHandler((request, response, accessDeniedException) -> {
                    response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                    response.setContentType("application/json");
                    response.getWriter().write(
                            "{\"status\":403,\"error\":\"Forbidden\"," +
                            "\"message\":\"You do not have permission to perform this action\"}");
                })
            )
            .authorizeHttpRequests(auth -> auth
                // Public
                .requestMatchers("/auth/**").permitAll()
                .requestMatchers(SWAGGER_PATHS).permitAll()

                // Resources — GET: ADMIN + USER; mutating: ADMIN only
                .requestMatchers(HttpMethod.GET, "/resources", "/resources/**")
                        .hasAnyRole("ADMIN", "USER")
                .requestMatchers(HttpMethod.POST, "/resources")
                        .hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/resources/**")
                        .hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/resources/**")
                        .hasRole("ADMIN")

                // Reservations — POST + GET: ADMIN + USER; PUT + DELETE: ADMIN only
                .requestMatchers(HttpMethod.POST, "/reservations")
                        .hasAnyRole("ADMIN", "USER")
                .requestMatchers(HttpMethod.GET, "/reservations", "/reservations/**")
                        .hasAnyRole("ADMIN", "USER")
                .requestMatchers(HttpMethod.PUT, "/reservations/**")
                        .hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/reservations/**")
                        .hasRole("ADMIN")

                // Everything else requires authentication
                .anyRequest().authenticated()
            )
            .authenticationProvider(authenticationProvider())
            .addFilterBefore(jwtAuthenticationFilter,
                    UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
