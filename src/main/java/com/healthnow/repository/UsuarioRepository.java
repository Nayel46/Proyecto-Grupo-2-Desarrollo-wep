

package com.healthnow.repository;

import com.healthnow.domain.Usuario;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

    // Buscar usuarios
    Usuario findByUsername(String username);

    Usuario findByCorreo(String correo);

    Usuario findByCedula(String cedula);

    // Usuarios activos
    List<Usuario> findByActivoTrue();

    // Buscar usuarios por rol
    List<Usuario> findDistinctByRoles_NombreOrderByNombreAscApellidosAsc(
            String nombreRol
    );

    // Buscar usuarios activos por rol
    List<Usuario> findDistinctByRoles_NombreAndActivoTrueOrderByNombreAscApellidosAsc(
            String nombreRol
    );

    // Buscar médicos por especialidad
    @Query("""
        SELECT DISTINCT u
        FROM Usuario u
        JOIN u.roles r
        JOIN u.especialidad e
        WHERE r.nombre = 'DOCTOR'
          AND u.activo = true
          AND e.activo = true
          AND e.idEspecialidad = :idEspecialidad
        ORDER BY u.nombre, u.apellidos
        """)
    List<Usuario> buscarMedicosPorEspecialidad(
            @Param("idEspecialidad") Integer idEspecialidad
    );

    // Obtener el nombre de la especialidad de un médico
    @Query("""
        SELECT e.nombre
        FROM Usuario u
        JOIN u.roles r
        JOIN u.especialidad e
        WHERE u.idUsuario = :idUsuario
          AND r.nombre = 'DOCTOR'
        """)
    String obtenerEspecialidadDoctor(
            @Param("idUsuario") Integer idUsuario
    );

    // Obtener el ID de la especialidad
    @Query("""
        SELECT e.idEspecialidad
        FROM Usuario u
        JOIN u.especialidad e
        JOIN u.roles r
        WHERE u.idUsuario = :idUsuario
          AND r.nombre = 'DOCTOR'
        """)
    Integer obtenerIdEspecialidadMedico(
            @Param("idUsuario") Integer idUsuario
    );

}
