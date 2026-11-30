
package com.healthnow.controller;

import com.healthnow.domain.Usuario;
import com.healthnow.service.UsuarioService;

import jakarta.validation.Valid;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    // ==========================================
    // LOGIN
    // ==========================================

    @GetMapping("/login")
    public String cargarPaginaLogin() {
        return "login";
    }

    // ==========================================
    // REGISTRO PÚBLICO DE PACIENTES
    // ==========================================

    @GetMapping("/registro")
    public String cargarPaginaRegistro(Model model) {

        model.addAttribute("usuario", new Usuario());

        return "registro";
    }

    @PostMapping("/registro")
    public String registrarUsuario(
            @Valid @ModelAttribute("usuario") Usuario usuario,
            BindingResult bindingResult,
            Model model) {

        if (bindingResult.hasErrors()) {
            return "registro";
        }

        try {

            usuarioService.registrarUsuario(usuario);

            return "redirect:/login?registroExitoso";

        } catch (DataIntegrityViolationException
                | IllegalArgumentException e) {

            model.addAttribute(
                    "error",
                    e.getMessage()
            );

            return "registro";
        }
    }

    // ==========================================
    // PERFIL
    // ==========================================

    @GetMapping("/perfil")
    public String mostrarPerfil(
            Authentication authentication,
            Model model) {

        if (authentication == null
                || !authentication.isAuthenticated()) {

            return "redirect:/login";
        }

        Usuario usuario =
                usuarioService.getUsuarioPorUsername(
                        authentication.getName()
                );

        if (usuario == null) {
            return "redirect:/login";
        }

        model.addAttribute("usuario", usuario);

        if (tieneRol(usuario, "DOCTOR")) {

            String especialidad =
                    usuarioService.obtenerEspecialidadDoctor(
                            usuario.getIdUsuario()
                    );

            model.addAttribute(
                    "especialidadMedico",
                    especialidad != null
                            ? especialidad
                            : "No asignada"
            );
        }

        return "usuario/perfil";
    }

    // ==========================================
    // MODIFICAR PERFIL
    // ==========================================

    @GetMapping("/perfil/modificar")
    public String mostrarModificarPerfil(
            Authentication authentication,
            Model model) {

        if (authentication == null
                || !authentication.isAuthenticated()) {

            return "redirect:/login";
        }

        Usuario usuario =
                usuarioService.getUsuarioPorUsername(
                        authentication.getName()
                );

        if (usuario == null) {
            return "redirect:/login";
        }

        model.addAttribute("usuario", usuario);

        return "usuario/modifica";
    }

    @PostMapping("/perfil/guardar")
    public String guardarPerfil(
            @ModelAttribute("usuario") Usuario datosActualizados,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (authentication == null
                || !authentication.isAuthenticated()) {

            return "redirect:/login";
        }

        try {

            usuarioService.actualizarPerfil(
                    authentication.getName(),
                    datosActualizados
            );

            redirectAttributes.addFlashAttribute(
                    "mensaje",
                    "La información personal se modificó correctamente."
            );

            return "redirect:/perfil";

        } catch (DataIntegrityViolationException
                | IllegalArgumentException e) {

            model.addAttribute("usuario", datosActualizados);
            model.addAttribute("error", e.getMessage());

            return "usuario/modifica";
        }
    }

    // ==========================================
    // EDITAR USUARIOS - ADMINISTRACIÓN
    // ==========================================

    @GetMapping("/admin/usuarios/{id}/editar")
    public String mostrarEditarUsuario(
            @PathVariable Integer id,
            Authentication authentication,
            Model model) {

        if (!esAdministrador(authentication)) {
            return "redirect:/perfil";
        }

        Usuario usuario =
                usuarioService.getUsuario(id).orElse(null);

        if (usuario == null
                || (!tieneRol(usuario, "PACIENTE")
                && !tieneRol(usuario, "DOCTOR"))) {

            return "redirect:/admin/usuarios";
        }

        model.addAttribute("usuario", usuario);

        cargarDatosEdicion(usuario, model);

        return "usuario/editar";
    }

    @PostMapping("/admin/usuarios/{id}/editar")
    public String guardarEdicionUsuario(
            @PathVariable Integer id,
            @ModelAttribute("usuario") Usuario datosActualizados,
            @RequestParam(required = false) Integer idEspecialidad,
            @RequestParam(required = false) String descripcion,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (!esAdministrador(authentication)) {
            return "redirect:/perfil";
        }

        try {

            Usuario original =
                    usuarioService.getUsuario(id).orElse(null);

            if (original == null) {
                return "redirect:/admin/usuarios";
            }

            if (tieneRol(original, "DOCTOR")) {

                usuarioService.modificarUsuarioAdministracion(
                        id,
                        datosActualizados,
                        idEspecialidad,
                        descripcion
                );

            } else {

                usuarioService.modificarUsuarioAdministracion(
                        id,
                        datosActualizados
                );
            }

            redirectAttributes.addFlashAttribute(
                    "mensaje",
                    "El usuario se modificó correctamente."
            );

            return "redirect:/admin/usuarios";

        } catch (DataIntegrityViolationException
                | IllegalArgumentException e) {

            datosActualizados.setIdUsuario(id);

            model.addAttribute("usuario", datosActualizados);
            model.addAttribute("error", e.getMessage());

            cargarDatosEdicion(
                    usuarioService.getUsuario(id).orElse(null),
                    model
            );

            return "usuario/editar";
        }
    }

    // ==========================================
    // REGISTRAR PACIENTE DESDE ADMINISTRACIÓN
    // ==========================================

    @GetMapping("/admin/usuarios/nuevo-paciente")
    public String mostrarFormularioPaciente(
            Authentication authentication,
            Model model) {

        if (!esAdministrador(authentication)) {
            return "redirect:/perfil";
        }

        model.addAttribute("usuario", new Usuario());

        return "usuario/agregar-paciente";
    }

    @PostMapping("/admin/usuarios/nuevo-paciente")
    public String guardarNuevoPaciente(
            @ModelAttribute("usuario") Usuario usuario,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (!esAdministrador(authentication)) {
            return "redirect:/perfil";
        }

        try {

            usuarioService.registrarUsuarioAdministracion(
                    usuario,
                    "PACIENTE"
            );

            redirectAttributes.addFlashAttribute(
                    "mensaje",
                    "El paciente se registró correctamente."
            );

            return "redirect:/admin/usuarios";

        } catch (IllegalArgumentException
                | DataIntegrityViolationException e) {

            model.addAttribute("error", e.getMessage());

            return "usuario/agregar-paciente";
        }
    }

    // ==========================================
    // REGISTRAR MÉDICO
    // ==========================================

    @GetMapping("/admin/usuarios/nuevo-doctor")
    public String mostrarFormularioDoctor(
            Authentication authentication,
            Model model) {

        if (!esAdministrador(authentication)) {
            return "redirect:/perfil";
        }

        model.addAttribute("usuario", new Usuario());

        model.addAttribute(
                "especialidades",
                usuarioService.getEspecialidadesActivas()
        );

        return "usuario/agregar-doctor";
    }

    @PostMapping("/admin/usuarios/nuevo-doctor")
    public String guardarNuevoDoctor(
            @ModelAttribute("usuario") Usuario usuario,
            @RequestParam Integer idEspecialidad,
            @RequestParam(required = false) String descripcion,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (!esAdministrador(authentication)) {
            return "redirect:/perfil";
        }

        try {

            usuarioService.registrarUsuarioAdministracion(
                    usuario,
                    "DOCTOR",
                    idEspecialidad,
                    descripcion
            );

            redirectAttributes.addFlashAttribute(
                    "mensaje",
                    "El médico se registró correctamente."
            );

            return "redirect:/admin/usuarios";

        } catch (IllegalArgumentException
                | DataIntegrityViolationException e) {

            model.addAttribute("usuario", usuario);
            model.addAttribute("error", e.getMessage());

            model.addAttribute(
                    "especialidades",
                    usuarioService.getEspecialidadesActivas()
            );

            return "usuario/agregar-doctor";
        }
    }

    // ==========================================
    // ADMINISTRAR USUARIOS
    // ==========================================

    @GetMapping("/admin/usuarios")
    public String administrarUsuarios(
            Authentication authentication,
            Model model) {

        if (!esAdministrador(authentication)) {
            return "redirect:/perfil";
        }

        Usuario usuario =
                usuarioService.getUsuarioPorUsername(
                        authentication.getName()
                );

        model.addAttribute("usuario", usuario);

        model.addAttribute(
                "pacientes",
                usuarioService.getPacientes()
        );

        model.addAttribute(
                "medicos",
                usuarioService.getMedicos()
        );

        model.addAttribute(
                "especialidades",
                usuarioService.getEspecialidadesActivas()
        );

        model.addAttribute("mostrarAdministracion", true);

        return "usuario/perfil";
    }

    // ==========================================
    // MÉTODOS AUXILIARES
    // ==========================================

    private boolean tieneRol(
            Usuario usuario,
            String nombreRol) {

        if (usuario == null || usuario.getRoles() == null) {
            return false;
        }

        return usuario.getRoles().stream()
                .anyMatch(rol ->
                        rol.getNombre().equalsIgnoreCase(nombreRol)
                );
    }

    private boolean esAdministrador(
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()) {

            return false;
        }

        Usuario administrador =
                usuarioService.getUsuarioPorUsername(
                        authentication.getName()
                );

        return tieneRol(administrador, "ADMIN");
    }

    private void cargarDatosEdicion(
            Usuario usuario,
            Model model) {

        if (usuario != null && tieneRol(usuario, "DOCTOR")) {

            model.addAttribute(
                    "especialidades",
                    usuarioService.getEspecialidadesActivas()
            );

            model.addAttribute(
                    "idEspecialidad",
                    usuarioService.obtenerIdEspecialidadMedico(
                            usuario.getIdUsuario()
                    )
            );
        }
    }
}
