package bosch.finanzas.transaccion;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import bosch.finanzas.categoria.Categoria;
import bosch.finanzas.cuenta.Cuenta;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "transacciones")
public class Transaccion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cuenta_id", nullable = false)
    private Cuenta cuenta;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    @Column(name = "importe", nullable = false, precision = 12, scale = 2)
    private BigDecimal importe;

    @Column(name = "fecha", nullable = false)
    private LocalDate fecha;

    @Column(name = "descripcion", length = 255)
    private String descripcion;

    @Column(name = "creado_en", nullable = false)
    private Instant creadoEn;

    protected Transaccion() {
    }

    public Transaccion(Cuenta cuenta, Categoria categoria, BigDecimal importe,
                       LocalDate fecha, String descripcion) {
        this.cuenta = cuenta;
        this.categoria = categoria;
        this.importe = importe;
        this.fecha = fecha;
        this.descripcion = (descripcion == null || descripcion.isBlank()) ? null : descripcion.trim();
        this.creadoEn = Instant.now();
    }

    public Long getId() { return id; }
    public Cuenta getCuenta() { return cuenta; }
    public Categoria getCategoria() { return categoria; }
    public BigDecimal getImporte() { return importe; }
    public LocalDate getFecha() { return fecha; }
    public String getDescripcion() { return descripcion; }
    public Instant getCreadoEn() { return creadoEn; }

    public void actualizar(Categoria categoria, BigDecimal importe, LocalDate fecha, String descripcion) {
        this.categoria = categoria;
        this.importe = importe;
        this.fecha = fecha;
        this.descripcion = (descripcion == null || descripcion.isBlank()) ? null : descripcion.trim();
    }
}