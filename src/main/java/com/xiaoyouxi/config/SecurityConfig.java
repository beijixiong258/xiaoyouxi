package com.xiaoyouxi.config;

import com.xiaoyouxi.security.PlayerPrincipal;
import com.xiaoyouxi.security.SessionGuard;
import com.xiaoyouxi.service.IMemberService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.session.HttpSessionEventPublisher;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService users(IMemberService members) {
        return username -> {
            var member = members.findByUsername(username);
            if (member == null) {
                throw new UsernameNotFoundException("登录失败");
            }
            return new PlayerPrincipal(member);
        };
    }

    @Bean
    HttpSessionEventPublisher sessionEvents() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, IMemberService members) throws Exception {
        // 保留 Spring Security 的 CSRF 保护，浏览器每次登录后重新获取令牌。
        http.authorizeHttpRequests(rules -> rules
                        .requestMatchers("/api/session", "/api/login", "/error").permitAll()
                        .requestMatchers("/api/password").authenticated()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/**", "/ws", "/ws/**").hasAnyRole("PLAYER", "ADMIN")
                        .anyRequest().permitAll())
                .addFilterBefore(new SessionGuard(members), AuthorizationFilter.class)
                .requestCache(cache -> cache.disable())
                .formLogin(form -> form.loginProcessingUrl("/api/login")
                        .successHandler((req, resp, auth) -> resp.setStatus(HttpServletResponse.SC_NO_CONTENT))
                        .failureHandler((req, resp, e) -> resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED)))
                .logout(logout -> logout.logoutUrl("/api/logout")
                        .logoutSuccessHandler((req, resp, auth) -> resp.setStatus(HttpServletResponse.SC_NO_CONTENT)))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((req, resp, e) -> resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED))
                        .accessDeniedHandler((req, resp, e) -> resp.setStatus(HttpServletResponse.SC_FORBIDDEN)));
        return http.build();
    }
}
