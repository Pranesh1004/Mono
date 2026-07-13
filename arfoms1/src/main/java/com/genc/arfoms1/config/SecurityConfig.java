package com.genc.arfoms1.config;

import java.util.List;
import java.util.Map;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Combined Spring Security configuration for ARFOMS modules.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    // Role names (without the ROLE_ prefix that Spring adds automatically).
    public static final String FLIGHT_SCHEDULER = "FLIGHT_SCHEDULER";
    public static final String RESERVATION_AGENT = "RESERVATION_AGENT";
    public static final String CREW = "CREW";
    public static final String LOYALTY_MANAGER = "LOYALTY_MANAGER";
    public static final String GROUND_STAFF = "GROUND_STAFF";

    /** Where each role should land after a successful login. */
    private static final Map<String, String> ROLE_HOME = Map.of(
            FLIGHT_SCHEDULER, "flights/index.html",
            RESERVATION_AGENT, "booking/index.html",
            CREW, "crew/index.html",
            LOYALTY_MANAGER, "loyalty/index.html",
            GROUND_STAFF, "checkin/search.html");

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public InMemoryUserDetailsManager userDetailsService(PasswordEncoder encoder) {
        UserDetails flightScheduler = User.withUsername("flightscheduler")
                .password(encoder.encode("flightscheduler"))
                .roles(FLIGHT_SCHEDULER)
                .build();

        UserDetails reservationAgent = User.withUsername("reservationagent")
                .password(encoder.encode("reservationagent"))
                .roles(RESERVATION_AGENT)
                .build();

        // Matches frontend crew_roster_management.js file credentials
        UserDetails crewScheduler = User.withUsername("scheduler")
                .password(encoder.encode("scheduler123"))
                .roles(CREW)
                .build();

        UserDetails loyaltyManager = User.withUsername("loyaltymanager")
                .password(encoder.encode("loyaltymanager"))
                .roles(LOYALTY_MANAGER)
                .build();

        UserDetails groundStaff = User.withUsername("groundstaff")
                .password(encoder.encode("groundstaff"))
                .roles(GROUND_STAFF)
                .build();

        UserDetails admin = User.withUsername("admin")
                .password(encoder.encode("admin"))
                .roles(FLIGHT_SCHEDULER, RESERVATION_AGENT, CREW, LOYALTY_MANAGER, GROUND_STAFF)
                .build();

        return new InMemoryUserDetailsManager(
                flightScheduler, reservationAgent, crewScheduler,
                loyaltyManager, groundStaff, admin);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // 1. Cross-Origin frontend resource allowances
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))

                // 2. CSRF disabled because static HTML pages call APIs via fetch()
                .csrf(csrf -> csrf.disable())

                // 3. Endpoint Authorization Controls across all modules
                .authorizeHttpRequests(auth -> auth
                        // Public/Static resources
                        .requestMatchers(
                                "/", "/login", "/login.html",
                                "/*.css", "/*.js", "/assets/**", "/assests/**",
                                "/favicon.ico", "/error").permitAll()

                        // Public allowance for flight schedules and dynamic check-in verification paths to prevent 401/403 drops
                        .requestMatchers("/api/v1/flights/**", "/flights/**").permitAll()
                        .requestMatchers("/api/checkin/**").permitAll()
                        .requestMatchers("/airline/api/seats").permitAll()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()

                        // Crew scheduling module
                        .requestMatchers("/api/crew/**").hasRole(CREW)

                        // Loyalty module
                        .requestMatchers("/api/loyalty/**").hasRole(LOYALTY_MANAGER)

                        // Seat inventory / boarding / payment / check-in (payment & booking require auth)
                        .requestMatchers("/api/payment", "/booking/**")
                        .hasAnyRole(RESERVATION_AGENT, GROUND_STAFF)

                        // SAFEGUARD: Everything else needs valid authentication
                        .anyRequest().authenticated()
                )

                // 4. Form Login Integration with Custom handlers for JSON redirection responses
                .formLogin(form -> form
                        .loginPage("/login.html")
                        .loginProcessingUrl("/login")
                        .successHandler(this::onLoginSuccess)
                        .failureHandler(this::onLoginFailure)
                        .permitAll())

                // 5. Basic Authentication fallback configuration for JS fetch authentication headers
                .httpBasic(Customizer.withDefaults())

                // 6. Logout Handling
                .logout(logout -> logout
                        .logoutSuccessUrl("/login.html")
                        .permitAll());

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        // Merged CORS strategy: Allows broad pattern matchers for smooth frontend execution
        configuration.setAllowedOriginPatterns(List.of(
                "http://localhost:*",
                "http://127.0.0.1:*"));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Cache-Control", "Content-Type", "*"));
        configuration.setExposedHeaders(List.of("Authorization"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    private void onLoginSuccess(jakarta.servlet.http.HttpServletRequest request,
                                jakarta.servlet.http.HttpServletResponse response,
                                org.springframework.security.core.Authentication authentication)
            throws java.io.IOException {

        String redirect = "search-flights.html";
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            String role = authority.getAuthority().replace("ROLE_", "");
            if (ROLE_HOME.containsKey(role)) {
                redirect = ROLE_HOME.get(role);
                break;
            }
        }

        response.setStatus(HttpStatus.OK.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(
                "{\"success\":true,\"username\":\"" + authentication.getName()
                        + "\",\"redirect\":\"" + redirect + "\"}");
    }

    private void onLoginFailure(jakarta.servlet.http.HttpServletRequest request,
                                jakarta.servlet.http.HttpServletResponse response,
                                org.springframework.security.core.AuthenticationException exception)
            throws java.io.IOException {

        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(
                "{\"success\":false,\"message\":\"Invalid username or password\"}");
    }
}