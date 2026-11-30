
package com.healthnow.config;

import com.healthnow.service.UsuarioDetailsService;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    // ==========================================
    // CIFRADO DE CONTRASEÑAS
    // ==========================================

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // ==========================================
    // AUTENTICACIÓN
    // ==========================================

    @Bean
    public DaoAuthenticationProvider authenticationProvider(
            UsuarioDetailsService usuarioDetailsService,
            PasswordEncoder passwordEncoder) {

        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider(usuarioDetailsService);

        provider.setPasswordEncoder(passwordEncoder);

        return provider;
    }

    // ==========================================
    // CONFIGURACIÓN DE SEGURIDAD
    // ==========================================

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            DaoAuthenticationProvider authenticationProvider)
            throws Exception {

        http
            .authenticationProvider(authenticationProvider)

            .authorizeHttpRequests(auth -> auth

                // Rutas públicas
                .requestMatchers(
                    "/",
                    "/login",
                    "/registro",
                    "/static.css",
                    "/css/**",
                    "/js/**",
                    "/images/**",
                    "/favicon.ico"
                ).permitAll()

                // Administración
                .requestMatchers("/admin/**")
                    .hasRole("ADMIN")

                // Médicos
                .requestMatchers("/doctor/**")
                    .hasRole("DOCTOR")

                // Pacientes
                .requestMatchers("/paciente/**")
                    .hasRole("PACIENTE")

                // Perfil
                .requestMatchers("/perfil/**")
                    .hasAnyRole("ADMIN", "DOCTOR", "PACIENTE")

                // Especialidades
                .requestMatchers("/especialidad/**")
                    .hasAnyRole("ADMIN", "DOCTOR", "PACIENTE")

                // Operaciones exclusivas de pacientes
                .requestMatchers(
                    "/cita/agendar",
                    "/cita/guardar",
                    "/cita/editar/**",
                    "/cita/actualizar/**",
                    "/cita/cancelar/**"
                ).hasRole("PACIENTE")

                // Consultas de citas
                .requestMatchers("/cita/**")
                    .hasAnyRole("PACIENTE", "DOCTOR")

                // Cualquier otra ruta requiere autenticación
                .anyRequest().authenticated()
            )

            // Inicio de sesión
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .usernameParameter("username")
                .passwordParameter("password")

                .successHandler((request, response, authentication) -> {
                    response.sendRedirect(
                        request.getContextPath() + "/"
                    );
                })

                .failureUrl("/login?error")
                .permitAll()
            )

            // Cierre de sesión
            .logout(logout -> logout
                .logoutSuccessUrl("/login?logout")
                .permitAll()
            );

        return http.build();
    }
}
