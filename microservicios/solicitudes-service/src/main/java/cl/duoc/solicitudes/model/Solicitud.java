package cl.duoc.solicitudes.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Entidad JPA: cada objeto es una fila de la tabla "solicitudes" en la base de datos.
 * Hibernate crea/actualiza la tabla automáticamente (spring.jpa.hibernate.ddl-auto=update).
 *
 * Los ids de usuario (solicitante y técnico) vienen del microservicio de usuarios: NO son
 * claves foráneas, porque cada microservicio tiene su propia base de datos. Por eso también
 * se guarda el nombre (dato "desnormalizado") para mostrarlo sin consultar al otro servicio.
 */
@Entity
@Table(name = "solicitudes")
public class Solicitud {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Código legible y único que se le muestra al usuario, por ejemplo REQ-3F9A1C2B. */
    @Column(nullable = false, unique = true, length = 20)
    private String codigo;

    @Column(nullable = false, length = 60)
    private String titulo;

    @Column(nullable = false, length = 500)
    private String descripcion;

    @Column(nullable = false, length = 60)
    private String categoria;

    @Column(nullable = false, length = 60)
    private String servicio;

    @Column(nullable = false, length = 20)
    private String estado;

    /** Ruta de la foto de evidencia en el teléfono que la tomó (opcional). */
    @Column(length = 500)
    private String evidenciaUri;

    /** Ubicación GPS donde se registró la solicitud (opcional). */
    private Double latitud;
    private Double longitud;

    /** Id y nombre del SOLICITANTE que la creó. */
    @Column(nullable = false)
    private Long usuarioId;

    @Column(length = 60)
    private String solicitanteNombre;

    /** Id y nombre del TECNICO asignado por el supervisor (null = sin asignar). */
    private Long tecnicoId;

    @Column(length = 60)
    private String tecnicoNombre;

    @Column(nullable = false)
    private LocalDateTime fechaCreacion;

    @Column(nullable = false)
    private LocalDateTime fechaActualizacion;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }

    public String getServicio() { return servicio; }
    public void setServicio(String servicio) { this.servicio = servicio; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public String getEvidenciaUri() { return evidenciaUri; }
    public void setEvidenciaUri(String evidenciaUri) { this.evidenciaUri = evidenciaUri; }

    public Double getLatitud() { return latitud; }
    public void setLatitud(Double latitud) { this.latitud = latitud; }

    public Double getLongitud() { return longitud; }
    public void setLongitud(Double longitud) { this.longitud = longitud; }

    public Long getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Long usuarioId) { this.usuarioId = usuarioId; }

    public String getSolicitanteNombre() { return solicitanteNombre; }
    public void setSolicitanteNombre(String solicitanteNombre) { this.solicitanteNombre = solicitanteNombre; }

    public Long getTecnicoId() { return tecnicoId; }
    public void setTecnicoId(Long tecnicoId) { this.tecnicoId = tecnicoId; }

    public String getTecnicoNombre() { return tecnicoNombre; }
    public void setTecnicoNombre(String tecnicoNombre) { this.tecnicoNombre = tecnicoNombre; }

    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(LocalDateTime fechaCreacion) { this.fechaCreacion = fechaCreacion; }

    public LocalDateTime getFechaActualizacion() { return fechaActualizacion; }
    public void setFechaActualizacion(LocalDateTime fechaActualizacion) { this.fechaActualizacion = fechaActualizacion; }
}
