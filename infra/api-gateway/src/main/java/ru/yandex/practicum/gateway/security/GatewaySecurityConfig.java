package ru.yandex.practicum.gateway.security;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.gateway.config.GlobalCorsProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.userdetails.MapReactiveUserDetailsService;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebFluxSecurity
@EnableConfigurationProperties(GatewaySecurityProperties.class)
public class GatewaySecurityConfig {

    private static final String USER = "USER";
    private static final String ADMIN = "ADMIN";

    private static final String[] DOCS_PATHS = {
            "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/webjars/**"
    };
    private static final String[] SHOP_PATHS = {
            "/api/products/**", "/api/categories/**", "/api/inventory/**"
    };

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .logout(ServerHttpSecurity.LogoutSpec::disable)
                .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
                .cors(Customizer.withDefaults())
                .httpBasic(Customizer.withDefaults())
                .authorizeExchange(exchanges -> exchanges
                        .pathMatchers(HttpMethod.OPTIONS).permitAll()
                        .pathMatchers(DOCS_PATHS).permitAll()
                        .pathMatchers(HttpMethod.GET, SHOP_PATHS).permitAll()
                        .pathMatchers(HttpMethod.POST, SHOP_PATHS).hasRole(ADMIN)
                        .pathMatchers(HttpMethod.PUT, SHOP_PATHS).hasRole(ADMIN)
                        .pathMatchers(HttpMethod.PATCH, SHOP_PATHS).hasRole(ADMIN)
                        .pathMatchers(HttpMethod.DELETE, SHOP_PATHS).hasRole(ADMIN)
                        .pathMatchers(HttpMethod.GET, "/api/orders").hasRole(ADMIN)
                        .pathMatchers(HttpMethod.GET, "/api/orders/by-email", "/api/orders/{id}").hasRole(USER)
                        .pathMatchers(HttpMethod.POST, "/api/orders/**").hasRole(USER)
                        .anyExchange().denyAll())
                .build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(GlobalCorsProperties corsProperties) {
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.setCorsConfigurations(corsProperties.getCorsConfigurations());
        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public MapReactiveUserDetailsService userDetailsService(GatewaySecurityProperties properties,
                                                            PasswordEncoder passwordEncoder) {
        List<UserDetails> users = properties.users().stream()
                .map(user -> toUserDetails(user, passwordEncoder))
                .toList();
        return new MapReactiveUserDetailsService(users);
    }

    private UserDetails toUserDetails(GatewaySecurityProperties.UserProperties user, PasswordEncoder passwordEncoder) {
        return User.withUsername(user.username())
                .password(passwordEncoder.encode(user.password()))
                .roles(user.roles().toArray(String[]::new))
                .build();
    }
}
