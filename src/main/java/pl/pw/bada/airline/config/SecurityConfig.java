package pl.pw.bada.airline.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR).permitAll()
                        .requestMatchers("/", "/login", "/register", "/rezerwacja/**", "/favicon.ico", "/css/**", "/js/**", "/webjars/**", "/h2-console/**", "/error/**").permitAll()
                        .requestMatchers("/admin/panel").hasAnyRole("ADMIN", "STAFF", "FINANCE")
                        .requestMatchers("/admin/klienci/**", "/admin/loty/*/manifest").hasAnyRole("ADMIN", "STAFF")
                        .requestMatchers("/admin/finanse/**", "/admin/taryfy/**").hasAnyRole("ADMIN", "FINANCE")
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers("/pax/**").hasRole("PAX")
                        .requestMatchers("/crew/**").hasRole("CREW")
                        .anyRequest().authenticated()
                )
                .csrf(csrf -> csrf.ignoringRequestMatchers("/h2-console/**", "/logout"))
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
                .formLogin(form -> form
                        .loginPage("/login")
                        .successHandler((request, response, authentication) -> {
                            String redirectUrl = request.getParameter("redirect");
                            if (redirectUrl != null && redirectUrl.startsWith("/")
                                    && !redirectUrl.startsWith("//") && !redirectUrl.startsWith("/\\")) {
                                response.sendRedirect(redirectUrl);
                            } else {
                                response.sendRedirect("/dashboard");
                            }
                        })
                        .failureUrl("/login?error=true")
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/?logout=true")
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll()
                )
                .exceptionHandling(ex -> ex
                        .accessDeniedPage("/error/403")
                );

        return http.build();
    }
}