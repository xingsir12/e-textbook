package ru.xing.springcourse.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import ru.xing.springcourse.services.CustomUserDetailsService;
import ru.xing.springcourse.services.UserService;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final CustomUserDetailsService userDetailsService;

    public SecurityConfig(CustomUserDetailsService userDetailsService) {
        this.userDetailsService = userDetailsService;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        // Публичный доступ
                        .requestMatchers("/", "/login", "/register", "/css/**", "/js/**", "/images/**").permitAll()
                        .requestMatchers("/webjars/**").permitAll()

                        // Доступ для учеников (USER) - чтение материалов и прохождение тестов
                        .requestMatchers("/topics", "/topics/{id}", "/chapters/{id}").hasAnyRole("USER", "ADMIN", "SUPER_ADMIN")
                        .requestMatchers("/quizzes/{id}/start", "/quizzes/{id}/submit", "/quizzes/result/{id}").hasAnyRole("USER", "ADMIN", "SUPER_ADMIN")
                        .requestMatchers("/progress/my").hasAnyRole("USER", "ADMIN", "SUPER_ADMIN")
                        .requestMatchers("/progress/leaderboard").hasAnyRole("USER", "ADMIN", "SUPER_ADMIN")

                        // Доступ для учителей (ADMIN) - создание и редактирование контента
                        .requestMatchers("/topics/new", "/topics/*/edit", "/topics/*/delete").hasAnyRole("ADMIN", "SUPER_ADMIN")
                        .requestMatchers("/chapters/new", "/chapters/*/edit", "/chapters/*/delete").hasAnyRole("ADMIN", "SUPER_ADMIN")
                        .requestMatchers("/quizzes/new", "/quizzes/*/edit", "/quizzes/*/delete").hasAnyRole("ADMIN", "SUPER_ADMIN")
                        .requestMatchers("/content-blocks/**", "/media/**").hasAnyRole("ADMIN", "SUPER_ADMIN")
                        .requestMatchers("/teacher/**").hasAnyRole("ADMIN", "SUPERADMIN")

                        // Доступ только для директора (SUPER_ADMIN) - управление пользователями
                        .requestMatchers("/users/**", "/admin/**").hasRole("SUPER_ADMIN")

                        // Все остальные запросы требуют авторизации
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .successHandler((request, response, authentication) -> {
                            // Перенаправление в зависимости от роли
                            String role = authentication.getAuthorities().iterator().next().getAuthority();
                            if (role.equals("ROLE_SUPER_ADMIN")) {
                                response.sendRedirect("/admin/dashboard");
                            } else if (role.equals("ROLE_ADMIN")) {
                                response.sendRedirect("/topics");
                            } else {
                                response.sendRedirect("/topics");
                            }
                        })
                        .failureUrl("/login?error=true")
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/?logout=true")
                        .permitAll()
                )
                .exceptionHandling(exception -> exception
                        .accessDeniedPage("/access-denied")
                )
                .csrf(csrf -> csrf.disable()); // Временно отключаем CSRF

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

}
