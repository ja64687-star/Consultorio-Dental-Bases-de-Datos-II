
DROP DATABASE IF EXISTS consultorio_dental;
CREATE DATABASE consultorio_dental;
USE consultorio_dental;

-- 1. TABLAS CATÁLOG
CREATE TABLE roles (
    id_rol INT AUTO_INCREMENT PRIMARY KEY,
    nombre_rol VARCHAR(30) NOT NULL UNIQUE
);

CREATE TABLE estados_cita (
    id_estado INT AUTO_INCREMENT PRIMARY KEY,
    nombre_estado VARCHAR(30) NOT NULL UNIQUE
);

CREATE TABLE usuarios (
    id_usuario INT AUTO_INCREMENT PRIMARY KEY,
    clave_empleado VARCHAR(20) NOT NULL UNIQUE,
    correo VARCHAR(100) NOT NULL UNIQUE,
    nombre VARCHAR(80) NOT NULL,
    password VARCHAR(100) NOT NULL,
    id_rol INT NOT NULL,
    CONSTRAINT fk_usuario_rol FOREIGN KEY (id_rol) REFERENCES roles(id_rol)
);

CREATE TABLE pacientes (
    id_paciente INT AUTO_INCREMENT PRIMARY KEY,
    curp VARCHAR(18) NOT NULL UNIQUE,
    correo VARCHAR(100) NOT NULL UNIQUE,
    nombre VARCHAR(60) NOT NULL,
    apellidos VARCHAR(80) NOT NULL,
    telefono VARCHAR(15) NOT NULL,
    fecha_nacimiento DATE NOT NULL
);

CREATE TABLE tratamientos (
    id_tratamiento INT AUTO_INCREMENT PRIMARY KEY,
    codigo VARCHAR(20) NOT NULL UNIQUE,
    nombre VARCHAR(80) NOT NULL UNIQUE,
    costo DECIMAL(10, 2) NOT NULL CHECK (costo > 0)
);

CREATE TABLE citas (
    id_cita INT AUTO_INCREMENT PRIMARY KEY,
    folio VARCHAR(20) NOT NULL UNIQUE,
    fecha DATE NOT NULL,
    hora TIME NOT NULL,
    id_paciente INT NOT NULL,
    id_usuario INT NOT NULL,
    id_estado INT NOT NULL,
    CONSTRAINT fk_cita_paciente FOREIGN KEY (id_paciente) REFERENCES pacientes(id_paciente),
    CONSTRAINT fk_cita_usuario FOREIGN KEY (id_usuario) REFERENCES usuarios(id_usuario),
    CONSTRAINT fk_cita_estado FOREIGN KEY (id_estado) REFERENCES estados_cita(id_estado)
);

CREATE TABLE detalle_consulta (
    id_cita INT NOT NULL,
    id_tratamiento INT NOT NULL,
    cantidad INT NOT NULL CHECK (cantidad > 0),
    precio_aplicado DECIMAL(10, 2) NOT NULL CHECK (precio_aplicado >= 0),
    diagnostico VARCHAR(255) NOT NULL,
    PRIMARY KEY (id_cita, id_tratamiento),
    CONSTRAINT fk_detalle_cita FOREIGN KEY (id_cita) REFERENCES citas(id_cita),
    CONSTRAINT fk_detalle_tratamiento FOREIGN KEY (id_tratamiento) REFERENCES tratamientos(id_tratamiento)
);

CREATE TABLE pagos (
    id_pago INT AUTO_INCREMENT PRIMARY KEY,
    folio_pago VARCHAR(20) NOT NULL UNIQUE,
    id_cita INT NOT NULL UNIQUE,
    fecha_pago DATE NOT NULL,
    monto DECIMAL(10, 2) NOT NULL CHECK (monto >= 0),
    metodo_pago VARCHAR(30) NOT NULL,
    CONSTRAINT fk_pago_cita FOREIGN KEY (id_cita) REFERENCES citas(id_cita)
);

CREATE INDEX idx_usuarios_rol ON usuarios(id_rol);
CREATE INDEX idx_citas_paciente ON citas(id_paciente);
CREATE INDEX idx_citas_usuario ON citas(id_usuario);
CREATE INDEX idx_citas_fecha ON citas(fecha);

CREATE VIEW vista_agenda_citas AS
SELECT c.id_cita, c.folio, c.fecha, c.hora,
       CONCAT(p.nombre, ' ', p.apellidos) AS paciente,
       u.nombre AS odontologo,
       e.nombre_estado AS estado
FROM citas c
INNER JOIN pacientes p ON c.id_paciente = p.id_paciente
INNER JOIN usuarios u ON c.id_usuario = u.id_usuario
INNER JOIN estados_cita e ON c.id_estado = e.id_estado;

CREATE VIEW vista_resumen_ingresos AS
SELECT t.nombre AS tratamiento,
       COUNT(dc.id_cita) AS veces_aplicado,
       SUM(dc.cantidad * dc.precio_aplicado) AS total_generado
FROM tratamientos t
INNER JOIN detalle_consulta dc ON t.id_tratamiento = dc.id_tratamiento
GROUP BY t.nombre;

-- DATOS INICIALES DE PRUEBA
INSERT INTO roles (nombre_rol) VALUES ('Odontologo'), ('Recepcionista');
INSERT INTO estados_cita (nombre_estado) VALUES ('Programada'), ('Completada'), ('Cancelada');

INSERT INTO usuarios (clave_empleado, correo, nombre, password, id_rol) VALUES
('OD-001', 'doctor@dental.com', 'Dr. Armando Lopez', '12345', 1),
('REC-001', 'recepcion@dental.com', 'Ana Martinez', '12345', 2);

INSERT INTO tratamientos (codigo, nombre, costo) VALUES
('TR-01', 'Limpieza Dental', 600.00),
('TR-02', 'Resina Simple', 850.00),
('TR-03', 'Extraccion Simple', 1200.00);


DROP USER IF EXISTS 'app_dental'@'localhost';
CREATE USER 'app_dental'@'localhost' IDENTIFIED BY 'Dental2026!';
GRANT SELECT, INSERT, UPDATE, DELETE ON consultorio_dental.* TO 'app_dental'@'localhost';
REVOKE DELETE ON consultorio_dental.* FROM 'app_dental'@'localhost';
FLUSH PRIVILEGES;