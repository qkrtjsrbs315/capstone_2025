package com.smu.capstone.config;

import com.smu.capstone.jwt.JwtAuthenticationFilter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.CorsFilter;

@Configuration
@EnableWebSecurity
@Slf4j
public class WebSecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public WebSecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> {}) // WebMvcConfig에서 설정한 CORS 적용
                .csrf(AbstractHttpConfigurer::disable) // CSRF 보호 비활성화
                .httpBasic(AbstractHttpConfigurer::disable) // 기본 인증 비활성화
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS) // 세션을 사용하지 않음
                )
//                .authorizeHttpRequests(auth -> auth
//                        .requestMatchers("/", "/users/login", "/users/logout", "/users/join", "/users/sellers/join", "/category/**", "/users/**", "/h2-console/**").permitAll() // H2 콘솔 허용
//                        .anyRequest().authenticated() // 나머지 요청은 인증 필요
//                )
//                .authorizeHttpRequests(auth -> auth
//                        .anyRequest().permitAll() // ✅ 모든 요청 허용
//                )
                // JwtAuthenticationFilter를 CorsFilter 다음에 추가
                .addFilterAfter(jwtAuthenticationFilter, CorsFilter.class);

        // H2 콘솔이 iframe에서 로드되기 때문에 프레임 옵션 설정
        http.headers().frameOptions().sameOrigin();

        return http.build();
    }
}
