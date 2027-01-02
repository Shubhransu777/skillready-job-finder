package com.jobfinder.config;

import com.jobfinder.auth.AuthService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.stereotype.Component;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Value("${spring.h2.console.enabled:false}")
    private boolean h2ConsoleEnabled;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers(
                            "/",
                            "/jobs",
                            "/jobs/*",
                            "/auth/**",
                            "/alerts/unsubscribe",
                            "/ping",
                            "/robots.txt",
                            "/sitemap.xml",
                            "/favicon.ico",
                            "/actuator/health",
                            "/actuator/info",
                            "/internal/schedules/**",
                            "/css/**",
                            "/js/**",
                            "/images/**",
                            "/error"
                    ).permitAll();
                    if (h2ConsoleEnabled) {
                        auth.requestMatchers("/h2-console/**").permitAll();
                    }
                    auth.requestMatchers("/admin/**").hasRole("ADMIN");
                    auth.requestMatchers("/recruiter/**").hasAnyRole("RECRUITER", "ADMIN");
                    auth.anyRequest().authenticated();
                })
                .formLogin(form -> form
                        .loginPage("/auth/login")
                        .loginProcessingUrl("/auth/login")
                        .usernameParameter("email")
                        .passwordParameter("password")
                        .defaultSuccessUrl("/dashboard", false)
                        .failureUrl("/auth/login?error=true")
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/auth/logout")
                        .logoutSuccessUrl("/?logout=true")
                        .invalidateHttpSession(true)
                        .deleteCookies("SESSION")
                        .permitAll()
                )
                .csrf(csrf -> {
                    if (h2ConsoleEnabled) {
                        csrf.ignoringRequestMatchers("/internal/schedules/**", "/h2-console/**");
                    } else {
                        csrf.ignoringRequestMatchers("/internal/schedules/**");
                    }
                });

        if (h2ConsoleEnabled) {
            http.headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()));
        }

        return http.build();
    }

    @Component
    public static class AuthEventsListener {
        private final AuthService authService;

        public AuthEventsListener(AuthService authService) {
            this.authService = authService;
        }

        @EventListener
        public void onFailure(AuthenticationFailureBadCredentialsEvent event) {
            Object principal = event.getAuthentication().getPrincipal();
            if (principal instanceof String email) {
                authService.recordFailedLogin(email);
            }
        }

        @EventListener
        public void onSuccess(AuthenticationSuccessEvent event) {
            String email = event.getAuthentication().getName();
            authService.recordSuccessfulLogin(email);
        }
    }
}
