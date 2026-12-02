package com.hospital.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/css/**", "/js/**", "/img/**", "/vendor/**", "/login", "/error").permitAll()
                        // Quản trị dữ liệu, tiền xử lý, chạy thuật toán, kích hoạt mô hình: ADMIN
                        .requestMatchers(HttpMethod.POST,
                                "/api/datasets/**",
                                "/api/preprocessing/**",
                                "/api/mining/**",
                                "/api/evaluation/**",
                                "/api/models/**",
                                "/datasets/**",
                                "/preprocessing/**",
                                "/mining/**",
                                "/evaluation/**",
                                "/models/**"
                        ).hasRole("ADMIN")
                        .requestMatchers("/audit-logs/**").hasRole("ADMIN")
                        // Tra cứu tổ hợp thuốc, xem danh mục thuốc, lập đơn minh họa: ADMIN hoặc DOCTOR
                        .requestMatchers("/api/recommendations/**", "/api/drugs/**", "/api/models/active",
                                "/api/datasets/**", "/api/transactions/**", "/api/mining/**", "/api/evaluation/**")
                        .hasAnyRole("ADMIN", "DOCTOR")
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/", true)
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .permitAll()
                )
                .csrf(csrf -> csrf
                        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
                )
                .httpBasic(Customizer.withDefaults());

        return http.build();
    }
}
