package com.lksupply.lksupply2.config;

import com.lksupply.lksupply2.security.JwtAuthFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import java.util.List;

@Configuration
public class SecurityConfig {
    @org.springframework.beans.factory.annotation.Value("${app.hosted:true}")
    private boolean hosted;
    private final JwtAuthFilter jwtAuthFilter;

    public SecurityConfig(JwtAuthFilter jwtAuthFilter) {
        this.jwtAuthFilter = jwtAuthFilter;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) {
        http.csrf(csrf -> csrf.csrfTokenRepository(new org.springframework.security.web.csrf.CookieCsrfTokenRepository()));
        http
                .cors(cors -> cors.configurationSource(request -> {
                    CorsConfiguration config = new CorsConfiguration();
                    config.setAllowedOrigins(hosted ? List.of("https://national-food-supply-chain.vercel.app") : List.of("http://localhost:5173"));
                    config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
                    config.setAllowedHeaders(List.of("*"));
                    config.setAllowCredentials(true);
                    return config;
                }))
                .sessionManagement(sess -> sess.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> {
                    if (hosted) {
                        auth.requestMatchers("/health", "/api/auth/login", "/api/auth/register", "/api/auth/csrf", "/api/auth/logout").permitAll()
                            .requestMatchers("/api/auth/me", "/api/auth/password").authenticated()
                            .requestMatchers(org.springframework.http.HttpMethod.GET, "/api/marketplace", "/api/marketplace/uploads/**").authenticated()
                            .anyRequest().hasAnyRole("MANAGER","ADMIN");
                        return;
                    }
                    auth
                        .requestMatchers("/api/auth/**", "/api/reports/**", "/api/marketplace/uploads/**").permitAll()
                        .anyRequest().permitAll(); // Using permitAll for ease of dev, change to .authenticated() for prod
                });

        http.addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public BCryptPasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
}