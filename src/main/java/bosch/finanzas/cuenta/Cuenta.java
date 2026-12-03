package bosch.finanzas.cuenta;

import java.math.BigDecimal;
import java.time.Instant;

import bosch.finanzas.usuario.Usuario;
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
@Table(name = "cuentas")
public class Cuenta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "nombre", nullable = false, length = 60)
    private String nombre;

    @Column(name = "saldo_inicial", nullable = false, precision = 12, scale = 2)
    private BigDecimal saldoInicial;

    @Column(name = "creado_en", nullable = false)
    private Instant creadoEn;

    protected Cuenta() {
    }

    public Cuenta(Usuario usuario, String nombre, BigDecimal saldoInicial) {
        this.usuario = usuario;
        this.nombre = nombre.trim();
        this.saldoInicial = saldoInicial;
        this.creadoEn = Instant.now();
    }

    public Long getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public String getNombre() { return nombre; }
    public BigDecimal getSaldoInicial() { return saldoInicial; }
    public Instant getCreadoEn() { return creadoEn; }

    public void actualizar(String nombre, BigDecimal saldoInicial) {
        this.nombre = nombre.trim();
        this.saldoInicial = saldoInicial;
    }
}