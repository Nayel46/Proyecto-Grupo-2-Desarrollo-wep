

package com.healthnow.service;

import com.healthnow.domain.Cita;
import com.healthnow.domain.Usuario;
import com.healthnow.repository.CitaRepository;
import com.healthnow.repository.UsuarioRepository;

import jakarta.mail.MessagingException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CitaService {

    private static final Logger LOGGER =
            Logger.getLogger(CitaService.class.getName());

    private final CitaRepository citaRepository;
    private final UsuarioRepository usuarioRepository;
    private final CorreoService correoService;

    public CitaService(
            CitaRepository citaRepository,
            UsuarioRepository usuarioRepository,
            CorreoService correoService) {

        this.citaRepository = citaRepository;
        this.usuarioRepository = usuarioRepository;
        this.correoService = correoService;
    }

    // =========================================
    // LISTAR CITAS
    // =========================================

    @Transactional(readOnly = true)
    public List<Cita> listarPorPaciente(Integer idPaciente) {
        return citaRepository
                .findByPaciente_IdUsuarioOrderByFechaDescHoraDesc(idPaciente);
    }

    @Transactional(readOnly = true)
    public List<Cita> listarPorDoctor(Integer idDoctor) {
        return citaRepository
                .findByDoctor_IdUsuarioOrderByFechaAscHoraAsc(idDoctor);
    }

    @Transactional(readOnly = true)
    public List<Cita> listarPorDoctorYFecha(
            Integer idDoctor, LocalDate fecha) {

        return citaRepository
                .findByDoctor_IdUsuarioAndFechaOrderByHoraAsc(
                        idDoctor, fecha);
    }

    @Transactional(readOnly = true)
    public List<Cita> listarPendientesPorDoctor(Integer idDoctor) {
        return citaRepository
                .findByDoctor_IdUsuarioAndEstadoOrderByFechaAscHoraAsc(
                        idDoctor, "PENDIENTE");
    }

    // =========================================
    // BUSCAR CITA
    // =========================================

    @Transactional(readOnly = true)
    public Cita buscarPorId(Integer idCita) {
        return citaRepository.findById(idCita)
                .orElseThrow(() ->
                        new IllegalArgumentException("La cita no existe."));
    }

    // =========================================
    // VALIDAR DISPONIBILIDAD
    // =========================================

    @Transactional(readOnly = true)
    public boolean horarioDisponible(
            Integer idDoctor,
            LocalDate fecha,
            LocalTime hora) {

        return !citaRepository
                .existsByDoctor_IdUsuarioAndFechaAndHoraAndEstadoNot(
                        idDoctor, fecha, hora, "CANCELADA");
    }

    // =========================================
    // AGENDAR CITA
    // =========================================

    @Transactional
    public Cita agendar(
            Integer idPaciente,
            Integer idDoctor,
            LocalDate fecha,
            LocalTime hora,
            String motivo,
            String modalidad) {

        Usuario paciente = obtenerUsuario(idPaciente);
        Usuario doctor = obtenerUsuario(idDoctor);

        validarRol(paciente, "PACIENTE");
        validarRol(doctor, "DOCTOR");

        validarFechaHora(fecha, hora);
        validarMotivo(motivo);
        validarModalidad(modalidad);

        if (!horarioDisponible(idDoctor, fecha, hora)) {
            throw new IllegalArgumentException(
                    "El doctor ya tiene una cita en ese horario.");
        }

        Cita cita = new Cita();

        cita.setPaciente(paciente);
        cita.setDoctor(doctor);
        cita.setFecha(fecha);
        cita.setHora(hora);
        cita.setMotivo(motivo.trim());
        cita.setModalidad(modalidad.trim().toUpperCase());
        cita.setEstado("PENDIENTE");

        Cita citaGuardada = citaRepository.save(cita);

        enviarNotificacionCita(
                citaGuardada,
                "Nueva cita registrada - HealthNow",
                "La cita ha sido registrada correctamente.",
                "Se ha registrado una nueva cita en HealthNow."
        );

        return citaGuardada;
    }

    // =========================================
    // EDITAR CITA
    // =========================================

    @Transactional
    public Cita editar(
            Integer idCita,
            Integer idPaciente,
            Integer idDoctor,
            LocalDate fecha,
            LocalTime hora,
            String motivo,
            String modalidad) {

        Cita cita = buscarPorId(idCita);

        validarPropietario(cita, idPaciente);
        validarEstadoEditable(cita);
        validarFechaHora(fecha, hora);
        validarMotivo(motivo);
        validarModalidad(modalidad);

        Usuario doctor = obtenerUsuario(idDoctor);

        validarRol(doctor, "DOCTOR");

        boolean ocupado = citaRepository
                .existsByDoctor_IdUsuarioAndFechaAndHoraAndEstadoNotAndIdCitaNot(
                        idDoctor, fecha, hora, "CANCELADA", idCita);

        if (ocupado) {
            throw new IllegalArgumentException(
                    "El doctor ya tiene una cita en ese horario.");
        }

        cita.setDoctor(doctor);
        cita.setFecha(fecha);
        cita.setHora(hora);
        cita.setMotivo(motivo.trim());
        cita.setModalidad(modalidad.trim().toUpperCase());
        cita.setEstado("PENDIENTE");

        return citaRepository.save(cita);
    }

    // =========================================
    // CANCELAR CITA
    // =========================================

    @Transactional
    public void cancelar(Integer idCita, Integer idPaciente) {

        Cita cita = buscarPorId(idCita);

        validarPropietario(cita, idPaciente);
        validarEstadoEditable(cita);

        cita.setEstado("CANCELADA");

        Cita citaGuardada = citaRepository.save(cita);

        enviarNotificacionCita(
                citaGuardada,
                "Cita cancelada - HealthNow",
                "Tu cita ha sido cancelada correctamente.",
                "Una cita ha sido cancelada en HealthNow."
        );
    }

    // =========================================
    // CONFIRMAR CITA
    // =========================================

    @Transactional
    public void confirmarCita(Integer idCita, Integer idDoctor) {

        Usuario doctor = obtenerUsuario(idDoctor);

        validarRol(doctor, "DOCTOR");

        Cita cita = buscarPorId(idCita);

        if (!cita.getDoctor().getIdUsuario().equals(idDoctor)) {
            throw new IllegalArgumentException(
                    "No tiene permiso para confirmar esta cita.");
        }

        if (!"PENDIENTE".equalsIgnoreCase(cita.getEstado())) {
            throw new IllegalArgumentException(
                    "Solo se pueden confirmar citas pendientes.");
        }

        cita.setEstado("CONFIRMADA");

        Cita citaGuardada = citaRepository.save(cita);

        // Notificar que la cita fue confirmada
        enviarNotificacionCita(
                citaGuardada,
                "Cita confirmada - HealthNow",
                "Tu cita ha sido confirmada correctamente por el doctor.",
                "Has confirmado una cita en HealthNow."
        );
    }

    // =========================================
    // CAMBIAR ESTADO DE CITA
    // =========================================

    @Transactional
    public void cambiarEstadoCita(
            Integer idCita,
            Integer idDoctor,
            String nuevoEstado) {

        Usuario doctor = obtenerUsuario(idDoctor);

        validarRol(doctor, "DOCTOR");

        Cita cita = buscarPorId(idCita);

        if (!cita.getDoctor().getIdUsuario().equals(idDoctor)) {
            throw new IllegalArgumentException(
                    "No tiene permiso para modificar esta cita.");
        }

        if (nuevoEstado == null || nuevoEstado.isBlank()) {
            throw new IllegalArgumentException(
                    "Debe seleccionar un estado.");
        }

        String estado = nuevoEstado.trim().toUpperCase();

        if (!estado.equals("CONFIRMADA")
                && !estado.equals("CANCELADA")
                && !estado.equals("ATENDIDA")) {

            throw new IllegalArgumentException(
                    "El estado seleccionado no es válido.");
        }

        if ("CANCELADA".equalsIgnoreCase(cita.getEstado())
                || "ATENDIDA".equalsIgnoreCase(cita.getEstado())) {

            throw new IllegalArgumentException(
                    "No se puede modificar una cita cancelada o atendida.");
        }

        if ("ATENDIDA".equals(estado)
                && !"CONFIRMADA".equalsIgnoreCase(cita.getEstado())) {

            throw new IllegalArgumentException(
                    "Primero debe confirmar la cita.");
        }

        if ("ATENDIDA".equals(estado)
                && LocalDateTime.of(cita.getFecha(), cita.getHora())
                        .isAfter(LocalDateTime.now())) {

            throw new IllegalArgumentException(
                    "No se puede marcar como atendida una cita futura.");
        }

        cita.setEstado(estado);

        Cita citaGuardada = citaRepository.save(cita);

        // Notificación según el nuevo estado
        if ("CANCELADA".equals(estado)) {

            enviarNotificacionCita(
                    citaGuardada,
                    "Cita cancelada - HealthNow",
                    "Tu cita ha sido cancelada.",
                    "Una cita ha sido cancelada en HealthNow."
            );

        } else if ("CONFIRMADA".equals(estado)) {

            enviarNotificacionCita(
                    citaGuardada,
                    "Cita confirmada - HealthNow",
                    "Tu cita ha sido confirmada correctamente por el doctor.",
                    "Has confirmado una cita en HealthNow."
            );
        }
    }

    // =========================================
    // ENVIAR NOTIFICACIONES POR CORREO
    // =========================================

    private void enviarNotificacionCita(
            Cita cita,
            String asunto,
            String mensajePaciente,
            String mensajeDoctor) {

        Usuario paciente = cita.getPaciente();
        Usuario doctor = cita.getDoctor();

        String fecha = cita.getFecha().toString();
        String hora = cita.getHora().toString();

        String datosCita = """
                <h2>HealthNow</h2>
                <p><strong>Paciente:</strong> %s %s</p>
                <p><strong>Doctor:</strong> %s %s</p>
                <p><strong>Fecha:</strong> %s</p>
                <p><strong>Hora:</strong> %s</p>
                <p><strong>Modalidad:</strong> %s</p>
                <p><strong>Motivo:</strong> %s</p>
                <p><strong>Estado:</strong> %s</p>
                """.formatted(
                paciente.getNombre(),
                paciente.getApellidos(),
                doctor.getNombre(),
                doctor.getApellidos(),
                fecha,
                hora,
                cita.getModalidad(),
                cita.getMotivo(),
                cita.getEstado()
        );

        // Enviar correo al paciente
        enviarCorreoSeguro(
                paciente.getCorreo(),
                asunto,
                "<p>Hola " + paciente.getNombre() + ",</p>"
                + "<p>" + mensajePaciente + "</p>"
                + datosCita
        );

        // Enviar correo al doctor
        if (doctor.getCorreo() != null
                && !doctor.getCorreo().isBlank()
                && !doctor.getCorreo().equalsIgnoreCase(
                        paciente.getCorreo())) {

            enviarCorreoSeguro(
                    doctor.getCorreo(),
                    asunto,
                    "<p>Hola " + doctor.getNombre() + ",</p>"
                    + "<p>" + mensajeDoctor + "</p>"
                    + datosCita
            );
        }
    }

    // =========================================
    // ENVÍO SEGURO DE CORREOS
    // =========================================

    private void enviarCorreoSeguro(
            String destinatario,
            String asunto,
            String contenido) {

        if (destinatario == null || destinatario.isBlank()) {
            LOGGER.warning(
                    "No se pudo enviar el correo: destinatario vacío.");
            return;
        }

        try {
            correoService.enviarCorreoHtml(
                    destinatario,
                    asunto,
                    contenido
            );

        } catch (MessagingException | RuntimeException e) {

            LOGGER.log(
                    Level.WARNING,
                    "No se pudo enviar el correo a " + destinatario,
                    e
            );
        }
    }

    // =========================================
    // OBTENER USUARIO
    // =========================================

    private Usuario obtenerUsuario(Integer idUsuario) {

        return usuarioRepository.findById(idUsuario)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "El usuario no existe."));
    }

    // =========================================
    // VALIDAR ROL
    // =========================================

    private void validarRol(Usuario usuario, String rol) {

        boolean tieneRol = usuario.getRoles() != null
                && usuario.getRoles().stream()
                        .anyMatch(r ->
                                r.getNombre() != null
                                && r.getNombre().equalsIgnoreCase(rol));

        if (!tieneRol) {
            throw new IllegalArgumentException(
                    "El usuario no tiene el rol requerido: " + rol);
        }

        if (!usuario.isActivo()) {
            throw new IllegalArgumentException(
                    "El usuario está inactivo.");
        }
    }

    // =========================================
    // VALIDAR FECHA Y HORA
    // =========================================

    private void validarFechaHora(LocalDate fecha, LocalTime hora) {

        if (fecha == null || hora == null) {
            throw new IllegalArgumentException(
                    "Debe seleccionar una fecha y hora.");
        }

        if (!LocalDateTime.of(fecha, hora)
                .isAfter(LocalDateTime.now())) {

            throw new IllegalArgumentException(
                    "La fecha y hora deben ser futuras.");
        }
    }

    // =========================================
    // VALIDAR MOTIVO
    // =========================================

    private void validarMotivo(String motivo) {

        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException(
                    "Debe ingresar el motivo de la cita.");
        }

        if (motivo.length() > 500) {
            throw new IllegalArgumentException(
                    "El motivo no puede superar 500 caracteres.");
        }
    }

    // =========================================
    // VALIDAR MODALIDAD
    // =========================================

    private void validarModalidad(String modalidad) {

        if (modalidad == null
                || (!modalidad.trim().equalsIgnoreCase("PRESENCIAL")
                && !modalidad.trim().equalsIgnoreCase("VIRTUAL"))) {

            throw new IllegalArgumentException(
                    "Seleccione una modalidad válida.");
        }
    }

    // =========================================
    // VALIDAR PROPIETARIO
    // =========================================

    private void validarPropietario(
            Cita cita,
            Integer idPaciente) {

        if (idPaciente == null
                || !cita.getPaciente().getIdUsuario().equals(idPaciente)) {

            throw new IllegalArgumentException(
                    "No tiene permiso para modificar esta cita.");
        }
    }

    // =========================================
    // VALIDAR ESTADO EDITABLE
    // =========================================

    private void validarEstadoEditable(Cita cita) {

        if ("CANCELADA".equalsIgnoreCase(cita.getEstado())
                || "ATENDIDA".equalsIgnoreCase(cita.getEstado())) {

            throw new IllegalArgumentException(
                    "Esta cita ya no puede modificarse.");
        }
    }
}
