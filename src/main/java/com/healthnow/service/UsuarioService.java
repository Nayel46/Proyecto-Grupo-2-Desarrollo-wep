
package com.healthnow.service;

import com.healthnow.domain.Especialidad;
import com.healthnow.domain.Rol;
import com.healthnow.domain.Usuario;
import com.healthnow.repository.EspecialidadRepository;
import com.healthnow.repository.RolRepository;
import com.healthnow.repository.UsuarioRepository;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final EspecialidadRepository especialidadRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(
            UsuarioRepository usuarioRepository,
            EspecialidadRepository especialidadRepository,
            RolRepository rolRepository,
            PasswordEncoder passwordEncoder) {

        this.usuarioRepository = usuarioRepository;
        this.especialidadRepository = especialidadRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // ==========================================
    // CONSULTAS DE USUARIOS
    // ==========================================

    @Transactional(readOnly = true)
    public List<Usuario> getUsuarios(boolean activo) {

        if (activo) {
            return usuarioRepository.findByActivoTrue();
        }

        return usuarioRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<Usuario> getUsuario(Integer idUsuario) {
        return usuarioRepository.findById(idUsuario);
    }

    @Transactional(readOnly = true)
    public Usuario getUsuarioPorUsername(String username) {
        return usuarioRepository.findByUsername(username);
    }

    // ==========================================
    // REGISTRO DE USUARIOS
    // ==========================================

    @Transactional
    public Usuario registrarUsuario(Usuario usuario) {

        validarNuevoUsuario(usuario);

        Rol rolPaciente = obtenerRol("PACIENTE");

        usuario.setIdUsuario(null);
        usuario.setRoles(new HashSet<>(Set.of(rolPaciente)));
        usuario.setActivo(true);
        usuario.setEspecialidad(null);
        usuario.setDescripcionMedica(null);

        usuario.setPassword(
                passwordEncoder.encode(usuario.getPassword())
        );

        return usuarioRepository.save(usuario);
    }

    @Transactional
    public Usuario registrarUsuarioAdministracion(
            Usuario usuario,
            String rol) {

        return registrarUsuarioAdministracion(
                usuario,
                rol,
                null,
                null
        );
    }

    @Transactional
    public Usuario registrarUsuarioAdministracion(
            Usuario usuario,
            String nombreRol,
            Integer idEspecialidad,
            String descripcion) {

        String rolNormalizado = normalizarRol(nombreRol);

        if (!rolNormalizado.equals("PACIENTE")
                && !rolNormalizado.equals("DOCTOR")) {

            throw new IllegalArgumentException(
                    "El rol seleccionado no es válido."
            );
        }

        validarNuevoUsuario(usuario);

        Rol rol = obtenerRol(rolNormalizado);

        Especialidad especialidad = null;

        if (rolNormalizado.equals("DOCTOR")) {
            especialidad = validarEspecialidad(idEspecialidad);
        }

        usuario.setIdUsuario(null);
        usuario.setRoles(new HashSet<>(Set.of(rol)));
        usuario.setActivo(true);
        usuario.setEspecialidad(especialidad);
        usuario.setDescripcionMedica(descripcion);

        usuario.setPassword(
                passwordEncoder.encode(usuario.getPassword())
        );

        return usuarioRepository.save(usuario);
    }

    // ==========================================
    // PACIENTES Y MÉDICOS
    // ==========================================

    @Transactional(readOnly = true)
    public List<Usuario> getPacientes() {

        return usuarioRepository
                .findDistinctByRoles_NombreAndActivoTrueOrderByNombreAscApellidosAsc(
                        "PACIENTE"
                );
    }

    @Transactional(readOnly = true)
    public List<Usuario> getMedicos() {

        return usuarioRepository
                .findDistinctByRoles_NombreAndActivoTrueOrderByNombreAscApellidosAsc(
                        "DOCTOR"
                );
    }

    @Transactional(readOnly = true)
    public List<Usuario> getUsuariosPorRol(String nombreRol) {

        return usuarioRepository
                .findDistinctByRoles_NombreOrderByNombreAscApellidosAsc(
                        normalizarRol(nombreRol)
                );
    }

    @Transactional(readOnly = true)
    public List<Usuario> buscarMedicosPorEspecialidad(
            Integer idEspecialidad) {

        return usuarioRepository.buscarMedicosPorEspecialidad(
                idEspecialidad
        );
    }

    @Transactional(readOnly = true)
    public String obtenerEspecialidadDoctor(Integer idUsuario) {

        return usuarioRepository.obtenerEspecialidadDoctor(idUsuario);
    }

    @Transactional(readOnly = true)
    public Integer obtenerIdEspecialidadMedico(Integer idUsuario) {

        return usuarioRepository.obtenerIdEspecialidadMedico(idUsuario);
    }

    // ==========================================
    // ESPECIALIDADES
    // ==========================================

    @Transactional(readOnly = true)
    public List<Especialidad> getEspecialidadesActivas() {

        return especialidadRepository.findByActivoTrue();
    }

    @Transactional
    public void actualizarEspecialidadMedico(
            Integer idUsuario,
            Integer idEspecialidad) {

        Usuario usuario = obtenerUsuarioAdministrable(idUsuario);

        if (!tieneRol(usuario, "DOCTOR")) {
            throw new IllegalArgumentException(
                    "El usuario seleccionado no es médico."
            );
        }

        Especialidad especialidad =
                validarEspecialidad(idEspecialidad);

        usuario.setEspecialidad(especialidad);

        usuarioRepository.save(usuario);
    }

    // ==========================================
    // ACTUALIZAR PERFIL PERSONAL
    // ==========================================

    @Transactional
    public Usuario actualizarPerfil(
            String username,
            Usuario datosActualizados) {

        Usuario usuario =
                usuarioRepository.findByUsername(username);

        if (usuario == null) {
            throw new IllegalArgumentException(
                    "No se encontró el usuario."
            );
        }

        validarDatosPersonales(datosActualizados);

        validarCorreoDisponible(
                datosActualizados.getCorreo(),
                usuario.getIdUsuario()
        );

        usuario.setNombre(datosActualizados.getNombre().trim());
        usuario.setApellidos(datosActualizados.getApellidos().trim());
        usuario.setCorreo(datosActualizados.getCorreo().trim());
        usuario.setTelefono(datosActualizados.getTelefono());

        return usuarioRepository.save(usuario);
    }

    // ==========================================
    // MODIFICAR USUARIO DESDE ADMINISTRACIÓN
    // ==========================================

    @Transactional
    public Usuario modificarUsuarioAdministracion(
            Integer idUsuario,
            Usuario datosActualizados) {

        Usuario usuario = obtenerUsuarioAdministrable(idUsuario);

        validarDatosPersonales(datosActualizados);

        validarCorreoDisponible(
                datosActualizados.getCorreo(),
                idUsuario
        );

        usuario.setNombre(datosActualizados.getNombre().trim());
        usuario.setApellidos(datosActualizados.getApellidos().trim());
        usuario.setCorreo(datosActualizados.getCorreo().trim());
        usuario.setTelefono(datosActualizados.getTelefono());

        // Se conservan los roles, la contraseña y la especialidad.
        return usuarioRepository.save(usuario);
    }

    @Transactional
    public Usuario modificarUsuarioAdministracion(
            Integer idUsuario,
            Usuario datosActualizados,
            Integer idEspecialidad,
            String descripcion) {

        Usuario usuario = obtenerUsuarioAdministrable(idUsuario);

        validarDatosPersonales(datosActualizados);

        validarCorreoDisponible(
                datosActualizados.getCorreo(),
                idUsuario
        );

        if (tieneRol(usuario, "DOCTOR")) {

            Especialidad especialidad =
                    validarEspecialidad(idEspecialidad);

            usuario.setEspecialidad(especialidad);
            usuario.setDescripcionMedica(descripcion);
        }

        usuario.setNombre(datosActualizados.getNombre().trim());
        usuario.setApellidos(datosActualizados.getApellidos().trim());
        usuario.setCorreo(datosActualizados.getCorreo().trim());
        usuario.setTelefono(datosActualizados.getTelefono());

        return usuarioRepository.save(usuario);
    }

    // ==========================================
    // DESACTIVAR USUARIO
    // ==========================================

    @Transactional
    public void desactivarUsuario(Integer idUsuario) {

        Usuario usuario = obtenerUsuarioAdministrable(idUsuario);

        usuario.setActivo(false);

        usuarioRepository.save(usuario);
    }

    // ==========================================
    // VALIDACIONES Y MÉTODOS AUXILIARES
    // ==========================================

    private Rol obtenerRol(String nombreRol) {

        String nombre = normalizarRol(nombreRol);

        return rolRepository.findByNombre(nombre)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "No existe el rol: " + nombre
                        )
                );
    }

    private String normalizarRol(String nombreRol) {

        if (nombreRol == null || nombreRol.isBlank()) {
            throw new IllegalArgumentException(
                    "Debe especificar un rol."
            );
        }

        return nombreRol.trim().toUpperCase();
    }

    private boolean tieneRol(Usuario usuario, String nombreRol) {

        if (usuario.getRoles() == null) {
            return false;
        }

        return usuario.getRoles().stream()
                .anyMatch(rol ->
                        rol.getNombre().equalsIgnoreCase(nombreRol)
                );
    }

    private Usuario obtenerUsuarioAdministrable(Integer idUsuario) {

        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "No se encontró el usuario."
                        )
                );

        if (!tieneRol(usuario, "PACIENTE")
                && !tieneRol(usuario, "DOCTOR")) {

            throw new IllegalArgumentException(
                    "Este usuario no puede administrarse desde esta sección."
            );
        }

        return usuario;
    }

    private Especialidad validarEspecialidad(Integer idEspecialidad) {

        if (idEspecialidad == null) {
            throw new IllegalArgumentException(
                    "Debe seleccionar una especialidad."
            );
        }

        Especialidad especialidad =
                especialidadRepository.findById(idEspecialidad)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "La especialidad seleccionada no existe."
                                )
                        );

        if (!especialidad.isActivo()) {
            throw new IllegalArgumentException(
                    "La especialidad seleccionada no está activa."
            );
        }

        return especialidad;
    }

    private void validarNuevoUsuario(Usuario usuario) {

        validarDatosPersonales(usuario);

        if (usuario.getUsername() == null
                || usuario.getUsername().isBlank()
                || usuario.getUsername().trim().length() > 30) {

            throw new IllegalArgumentException(
                    "Ingrese un nombre de usuario válido."
            );
        }

        usuario.setUsername(usuario.getUsername().trim());

        if (usuario.getCedula() == null
                || usuario.getCedula().isBlank()
                || usuario.getCedula().trim().length() > 30) {

            throw new IllegalArgumentException(
                    "Ingrese una cédula válida."
            );
        }

        usuario.setCedula(usuario.getCedula().trim());

        if (usuario.getPassword() == null
                || usuario.getPassword().isBlank()) {

            throw new IllegalArgumentException(
                    "La contraseña es obligatoria."
            );
        }

        if (usuarioRepository.findByUsername(
                usuario.getUsername()) != null) {

            throw new IllegalArgumentException(
                    "El nombre de usuario ya está registrado."
            );
        }

        if (usuarioRepository.findByCedula(
                usuario.getCedula()) != null) {

            throw new IllegalArgumentException(
                    "La cédula ya está registrada."
            );
        }

        validarCorreoDisponible(usuario.getCorreo(), null);
    }

    private void validarDatosPersonales(Usuario usuario) {

        if (usuario == null
                || usuario.getNombre() == null
                || usuario.getNombre().isBlank()
                || usuario.getApellidos() == null
                || usuario.getApellidos().isBlank()
                || usuario.getCorreo() == null
                || usuario.getCorreo().isBlank()) {

            throw new IllegalArgumentException(
                    "El nombre, los apellidos y el correo son obligatorios."
            );
        }

        if (usuario.getNombre().length() > 60
                || usuario.getApellidos().length() > 100
                || usuario.getCorreo().length() > 150
                || (usuario.getTelefono() != null
                && usuario.getTelefono().length() > 25)) {

            throw new IllegalArgumentException(
                    "Uno de los campos supera la longitud permitida."
            );
        }

        if (!usuario.getCorreo().trim().matches(
                "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {

            throw new IllegalArgumentException(
                    "Ingrese un correo electrónico válido."
            );
        }
    }

    private void validarCorreoDisponible(
            String correo,
            Integer idUsuario) {

        Usuario existente =
                usuarioRepository.findByCorreo(correo.trim());

        if (existente != null
                && (idUsuario == null
                || !existente.getIdUsuario().equals(idUsuario))) {

            throw new IllegalArgumentException(
                    "El correo electrónico ya está registrado."
            );
        }
    }
}
