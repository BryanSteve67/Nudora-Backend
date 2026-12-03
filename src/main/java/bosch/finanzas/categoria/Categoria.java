package bosch.finanzas.categoria;

import java.time.Instant;

import bosch.finanzas.usuario.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "categorias")
public class Categoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "nombre", nullable = false, length = 60)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 7)
    private TipoCategoria tipo;

    @Column(name = "creado_en", nullable = false)
    private Instant creadoEn;

    protected Categoria() {
    }

    public Categoria(Usuario usuario, String nombre, TipoCategoria tipo) {
        this.usuario = usuario;
        this.nombre = nombre.trim();
        this.tipo = tipo;
        this.creadoEn = Instant.now();
    }

    public Long getId() { return id; }
    public Usuario getUsuario() { return usuario; }
    public String getNombre() { return nombre; }
    public TipoCategoria getTipo() { return tipo; }
    public Instant getCreadoEn() { return creadoEn; }

    public void renombrar(String nombre) {
        this.nombre = nombre.trim();
    }
}