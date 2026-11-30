
package com.healthnow.service;

import com.healthnow.domain.Usuario;
import com.healthnow.domain.Rol;

import java.util.stream.Collectors;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class UsuarioDetailsService implements UserDetailsService {

    private final UsuarioService usuarioService;

    public UsuarioDetailsService(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @Override
    public UserDetails loadUserByUsername(String username)
            throws UsernameNotFoundException {

        Usuario usuario =
                usuarioService.getUsuarioPorUsername(username);

        if (usuario == null) {
            throw new UsernameNotFoundException(
                    "No se encontró el usuario: " + username
            );
        }

        return User.withUsername(usuario.getUsername())
                .password(usuario.getPassword())

                // Cargar todos los roles del usuario
                .authorities(
                    usuario.getRoles().stream()
                        .map(Rol::getNombre)
                        .map(nombre -> "ROLE_" + nombre.toUpperCase())
                        .map(SimpleGrantedAuthority::new)
                        .collect(Collectors.toSet())
                )

                .disabled(!usuario.isActivo())
                .build();
    }
}
