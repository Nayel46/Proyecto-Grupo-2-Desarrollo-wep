
package com.healthnow.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "usuario")
public class Usuario implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_usuario")
    private Integer idUsuario;

    @NotBlank(message = "El nombre de usuario es obligatorio.")
    @Size(max = 30)
    @Column(nullable = false, length = 30, unique = true)
    private String username;

    @NotBlank(message = "La contraseña es obligatoria.")
    @Size(max = 255)
    @Column(nullable = false, length = 255)
    private String password;

    @NotBlank(message = "El nombre es obligatorio.")
    @Size(max = 60)
    @Column(nullable = false, length = 60)
    private String nombre;

    @NotBlank(message = "Los apellidos son obligatorios.")
    @Size(max = 100)
    @Column(nullable = false, length = 100)
    private String apellidos;

    @NotBlank(message = "La cédula es obligatoria.")
    @Size(max = 30)
    @Column(nullable = false, length = 30, unique = true)
    private String cedula;

    @NotBlank(message = "El correo es obligatorio.")
    @Email(message = "Ingrese un correo válido.")
    @Size(max = 150)
    @Column(nullable = false, length = 150, unique = true)
    private String correo;

    @Size(max = 25)
    @Column(length = 25)
    private String telefono;

    @Column(name = "foto_url", length = 1000)
    private String fotoUrl;

    @Column(nullable = false)
    private boolean activo = true;

    // Relación con los roles
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
        name = "usuario_rol",
        joinColumns = @JoinColumn(name = "id_usuario"),
        inverseJoinColumns = @JoinColumn(name = "id_rol")
    )
    private Set<Rol> roles = new HashSet<>();

    // Especialidad médica: solo aplica a usuarios con rol DOCTOR
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_especialidad")
    private Especialidad especialidad;

    @Size(max = 500)
    @Column(name = "descripcion_medica", length = 500)
    private String descripcionMedica;

    public Usuario() {
    }

    public Integer getIdUsuario() {
        return idUsuario;
    }

    public void setIdUsuario(Integer idUsuario) {
        this.idUsuario = idUsuario;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getApellidos() {
        return apellidos;
    }

    public void setApellidos(String apellidos) {
        this.apellidos = apellidos;
    }

    public String getCedula() {
        return cedula;
    }

    public void setCedula(String cedula) {
        this.cedula = cedula;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getFotoUrl() {
        return fotoUrl;
    }

    public void setFotoUrl(String fotoUrl) {
        this.fotoUrl = fotoUrl;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public Set<Rol> getRoles() {
        return roles;
    }

    public void setRoles(Set<Rol> roles) {
        this.roles = roles;
    }

    public Especialidad getEspecialidad() {
        return especialidad;
    }

    public void setEspecialidad(Especialidad especialidad) {
        this.especialidad = especialidad;
    }

    public String getDescripcionMedica() {
        return descripcionMedica;
    }

    public void setDescripcionMedica(String descripcionMedica) {
        this.descripcionMedica = descripcionMedica;
    }
}
