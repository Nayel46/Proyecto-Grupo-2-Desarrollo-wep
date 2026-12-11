

CREATE DATABASE IF NOT EXISTS healthnow
DEFAULT CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;

USE healthnow;

SET FOREIGN_KEY_CHECKS = 0;


CREATE TABLE IF NOT EXISTS especialidad (
    id_especialidad INT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(100) NOT NULL,
    comentarios VARCHAR(500),
    activo BIT(1) NOT NULL DEFAULT b'1',

    PRIMARY KEY (id_especialidad),
    UNIQUE KEY uk_especialidad_nombre (nombre)

) ENGINE=InnoDB
DEFAULT CHARSET=utf8mb4
COLLATE=utf8mb4_unicode_ci;



INSERT INTO especialidad (nombre, comentarios, activo)
VALUES
('Pediatría', 'Atención médica para niños y adolescentes', b'1'),
('Medicina General', 'Atención médica general para pacientes', b'1'),
('Cardiología', 'Diagnóstico y tratamiento de enfermedades del corazón', b'1'),
('Dermatología', 'Atención de enfermedades de la piel', b'1'),
('Ginecología', 'Atención de la salud ginecológica', b'1'),
('Neurología', 'Atención de enfermedades del sistema nervioso', b'1'),
('Ortopedia', 'Atención de problemas de huesos y articulaciones', b'1'),
('Oftalmología', 'Atención de la salud visual', b'1'),
('Odontología', 'Atención de la salud bucodental', b'1'),
('Psicología', 'Atención y acompañamiento psicológico', b'1')

ON DUPLICATE KEY UPDATE
nombre = VALUES(nombre);



CREATE TABLE IF NOT EXISTS usuario (
    id_usuario INT NOT NULL AUTO_INCREMENT,
    activo BIT(1) NOT NULL DEFAULT b'1',
    apellidos VARCHAR(100) NOT NULL,
    cedula VARCHAR(30) NOT NULL,
    correo VARCHAR(150) NOT NULL,
    nombre VARCHAR(60) NOT NULL,
    password VARCHAR(255) NOT NULL,
    telefono VARCHAR(25),
    username VARCHAR(30) NOT NULL,
    foto_url VARCHAR(500),

    id_especialidad INT NULL,
    descripcion_medica VARCHAR(500),

    PRIMARY KEY (id_usuario),

    UNIQUE KEY uk_usuario_cedula (cedula),
    UNIQUE KEY uk_usuario_correo (correo),
    UNIQUE KEY uk_usuario_username (username),

    CONSTRAINT fk_usuario_especialidad
        FOREIGN KEY (id_especialidad)
        REFERENCES especialidad(id_especialidad)

) ENGINE=InnoDB
DEFAULT CHARSET=utf8mb4
COLLATE=utf8mb4_unicode_ci;


CREATE TABLE IF NOT EXISTS rol (
    id_rol INT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(30) NOT NULL,
    descripcion VARCHAR(150),

    PRIMARY KEY (id_rol),
    UNIQUE KEY uk_rol_nombre (nombre)

) ENGINE=InnoDB
DEFAULT CHARSET=utf8mb4
COLLATE=utf8mb4_unicode_ci;



INSERT INTO rol (nombre, descripcion)
VALUES
('ADMIN', 'Administrador del sistema'),
('DOCTOR', 'Personal médico'),
('PACIENTE', 'Usuario paciente')

ON DUPLICATE KEY UPDATE
descripcion = VALUES(descripcion);


CREATE TABLE IF NOT EXISTS usuario_rol (
    id_usuario INT NOT NULL,
    id_rol INT NOT NULL,

    PRIMARY KEY (id_usuario, id_rol),

    CONSTRAINT fk_usuario_rol_usuario
        FOREIGN KEY (id_usuario)
        REFERENCES usuario(id_usuario),

    CONSTRAINT fk_usuario_rol_rol
        FOREIGN KEY (id_rol)
        REFERENCES rol(id_rol)

) ENGINE=InnoDB
DEFAULT CHARSET=utf8mb4
COLLATE=utf8mb4_unicode_ci;


DROP PROCEDURE IF EXISTS migrar_healthnow;

DELIMITER $$

CREATE PROCEDURE migrar_healthnow()
BEGIN


    IF NOT EXISTS (
        SELECT 1
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = 'usuario'
          AND COLUMN_NAME = 'id_especialidad'
    ) THEN
        ALTER TABLE usuario
        ADD COLUMN id_especialidad INT NULL;
    END IF;


    IF NOT EXISTS (
        SELECT 1
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = 'usuario'
          AND COLUMN_NAME = 'descripcion_medica'
    ) THEN
        ALTER TABLE usuario
        ADD COLUMN descripcion_medica VARCHAR(500) NULL;
    END IF;


    IF NOT EXISTS (
        SELECT 1
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = 'usuario'
          AND COLUMN_NAME = 'foto_url'
    ) THEN
        ALTER TABLE usuario
        ADD COLUMN foto_url VARCHAR(500) NULL;
    END IF;



    IF NOT EXISTS (
        SELECT 1
        FROM information_schema.TABLE_CONSTRAINTS
        WHERE CONSTRAINT_SCHEMA = DATABASE()
          AND TABLE_NAME = 'usuario'
          AND CONSTRAINT_NAME = 'fk_usuario_especialidad'
    ) THEN

        ALTER TABLE usuario
        ADD CONSTRAINT fk_usuario_especialidad
        FOREIGN KEY (id_especialidad)
        REFERENCES especialidad(id_especialidad);

    END IF;



    IF EXISTS (
        SELECT 1
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = 'usuario'
          AND COLUMN_NAME = 'rol'
    ) THEN


        UPDATE usuario
        SET rol = 'ADMIN'
        WHERE username = 'admin';

        UPDATE usuario
        SET rol = 'DOCTOR'
        WHERE username = 'medico';



        INSERT IGNORE INTO usuario_rol (
            id_usuario,
            id_rol
        )
        SELECT
            u.id_usuario,
            r.id_rol
        FROM usuario u
        INNER JOIN rol r
            ON r.nombre = u.rol;

        ALTER TABLE usuario
        DROP COLUMN rol;

    END IF;


    IF EXISTS (
        SELECT 1
        FROM information_schema.TABLES
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = 'medico'
    ) THEN

        UPDATE usuario u
        INNER JOIN medico m
            ON m.id_usuario = u.id_usuario
        SET
            u.id_especialidad = m.id_especialidad,
            u.descripcion_medica = m.descripcion
        WHERE u.id_especialidad IS NULL
           OR u.descripcion_medica IS NULL;

    END IF;

END$$

DELIMITER ;


INSERT INTO usuario (
    activo,
    apellidos,
    cedula,
    correo,
    nombre,
    password,
    telefono,
    username
)
SELECT
    b'1',
    'Sistema',
    'ADMIN001',
    'admin@healthnow.local',
    'Administrador',
    '$2a$10$CyaPKlgGlhV0BvphWBGyreOSBRZOu.XN4FfMh4ScXO.8Gc6/FwVUe',
    NULL,
    'admin'
WHERE NOT EXISTS (
    SELECT 1
    FROM usuario
    WHERE username = 'admin'
);



INSERT INTO usuario (
    activo,
    apellidos,
    cedula,
    correo,
    nombre,
    password,
    telefono,
    username
)
SELECT
    b'1',
    'Rodríguez Vargas',
    'MED001',
    'medico@healthnow.local',
    'Carlos',
    '$2a$10$CyaPKlgGlhV0BvphWBGyreOSBRZOu.XN4FfMh4ScXO.8Gc6/FwVUe',
    '8888-0000',
    'medico'
WHERE NOT EXISTS (
    SELECT 1
    FROM usuario
    WHERE username = 'medico'
);



CALL migrar_healthnow();

INSERT IGNORE INTO usuario_rol (id_usuario, id_rol)
SELECT
    u.id_usuario,
    r.id_rol
FROM usuario u
CROSS JOIN rol r
WHERE u.username = 'admin'
  AND r.nombre = 'ADMIN';


INSERT IGNORE INTO usuario_rol (id_usuario, id_rol)
SELECT
    u.id_usuario,
    r.id_rol
FROM usuario u
CROSS JOIN rol r
WHERE u.username = 'medico'
  AND r.nombre = 'DOCTOR';



UPDATE usuario u
INNER JOIN especialidad e
    ON e.nombre = 'Pediatría'
SET
    u.id_especialidad = e.id_especialidad,
    u.descripcion_medica = COALESCE(
        u.descripcion_medica,
        'Médico especializado en atención pediátrica'
    )
WHERE u.username = 'medico'
  AND u.id_especialidad IS NULL;



DROP PROCEDURE IF EXISTS migrar_healthnow;


CREATE TABLE IF NOT EXISTS cita (
    id_cita INT NOT NULL AUTO_INCREMENT,
    id_paciente INT NOT NULL,
    id_doctor INT NOT NULL,
    fecha DATE NOT NULL,
    hora TIME NOT NULL,
    motivo VARCHAR(500) NOT NULL,
    modalidad VARCHAR(20) NOT NULL DEFAULT 'PRESENCIAL',
    estado VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE',

    PRIMARY KEY (id_cita),

    KEY idx_cita_paciente (id_paciente),
    KEY idx_cita_doctor_fecha_hora (id_doctor, fecha, hora),

    CONSTRAINT fk_cita_paciente
        FOREIGN KEY (id_paciente)
        REFERENCES usuario(id_usuario),

    CONSTRAINT fk_cita_doctor
        FOREIGN KEY (id_doctor)
        REFERENCES usuario(id_usuario),

    CONSTRAINT chk_cita_modalidad
        CHECK (modalidad IN ('PRESENCIAL', 'VIRTUAL')),

    CONSTRAINT chk_cita_estado
        CHECK (estado IN (
            'PENDIENTE',
            'CONFIRMADA',
            'CANCELADA',
            'ATENDIDA'
        ))

) ENGINE=InnoDB
DEFAULT CHARSET=utf8mb4
COLLATE=utf8mb4_unicode_ci;


SET FOREIGN_KEY_CHECKS = 1;


SHOW TABLES;



SELECT
    u.id_usuario,
    u.username,
    u.nombre,
    u.apellidos,
    r.nombre AS rol,
    u.activo
FROM usuario u
LEFT JOIN usuario_rol ur
    ON ur.id_usuario = u.id_usuario
LEFT JOIN rol r
    ON r.id_rol = ur.id_rol
ORDER BY u.id_usuario;



SELECT
    u.id_usuario,
    u.username,
    u.nombre,
    u.apellidos
FROM usuario u
INNER JOIN usuario_rol ur
    ON ur.id_usuario = u.id_usuario
INNER JOIN rol r
    ON r.id_rol = ur.id_rol
WHERE r.nombre = 'PACIENTE';



SELECT
    u.id_usuario,
    u.username,
    u.nombre,
    u.apellidos,
    e.nombre AS especialidad,
    u.descripcion_medica
FROM usuario u
INNER JOIN usuario_rol ur
    ON ur.id_usuario = u.id_usuario
INNER JOIN rol r
    ON r.id_rol = ur.id_rol
LEFT JOIN especialidad e
    ON e.id_especialidad = u.id_especialidad
WHERE r.nombre = 'DOCTOR';



SELECT *
FROM especialidad;



SELECT
    c.id_cita,
    CONCAT(p.nombre, ' ', p.apellidos) AS paciente,
    CONCAT(d.nombre, ' ', d.apellidos) AS doctor,
    c.fecha,
    c.hora,
    c.motivo,
    c.modalidad,
    c.estado
FROM cita c
INNER JOIN usuario p
    ON c.id_paciente = p.id_usuario
INNER JOIN usuario d
    ON c.id_doctor = d.id_usuario
ORDER BY c.fecha, c.hora;



DESCRIBE usuario;
DESCRIBE rol;
DESCRIBE usuario_rol;
DESCRIBE especialidad;
DESCRIBE cita;

