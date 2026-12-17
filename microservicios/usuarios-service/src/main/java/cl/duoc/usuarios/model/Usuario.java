package cl.duoc.usuarios.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Entidad JPA de la tabla "usuarios".
 * La clave NUNCA se guarda en texto plano: se guarda su hash BCrypt en "claveHash".
 * Lo mismo pasa con el código de recuperación de clave (se guarda su hash y cuándo vence).
 */
@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String nombre;

    @Column(nullable = false, unique = true, length = 120)
    private String correo;

    @Column(nullable = false, length = 100)
    private String claveHash;

    /** Nombre de un valor del enum {@link Rol}: SOLICITANTE, TECNICO, SUPERVISOR o ADMIN. */
    @Column(nullable = false, length = 20)
    private String rol;

    @Column(nullable = false)
    private LocalDateTime fechaRegistro;

    /** Hash del código de 6 dígitos para recuperar la clave (null si no hay uno pendiente). */
    @Column(length = 100)
    private String codigoRecuperacionHash;

    /** Momento en que vence el código de recuperación. */
    private LocalDateTime codigoRecuperacionVence;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }

    public String getClaveHash() { return claveHash; }
    public void setClaveHash(String claveHash) { this.claveHash = claveHash; }

    public String getRol() { return rol; }
    public void setRol(String rol) { this.rol = rol; }

    public LocalDateTime getFechaRegistro() { return fechaRegistro; }
    public void setFechaRegistro(LocalDateTime fechaRegistro) { this.fechaRegistro = fechaRegistro; }

    public String getCodigoRecuperacionHash() { return codigoRecuperacionHash; }
    public void setCodigoRecuperacionHash(String codigoRecuperacionHash) { this.codigoRecuperacionHash = codigoRecuperacionHash; }

    public LocalDateTime getCodigoRecuperacionVence() { return codigoRecuperacionVence; }
    public void setCodigoRecuperacionVence(LocalDateTime codigoRecuperacionVence) { this.codigoRecuperacionVence = codigoRecuperacionVence; }
}
