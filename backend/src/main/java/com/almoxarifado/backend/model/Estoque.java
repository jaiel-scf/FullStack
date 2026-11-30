package com.almoxarifado.backend.model;
import jakarta.persistence.*;

@Entity
@Table(name="estoques")
public class Estoque {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @Column(nullable=false, length=120, unique=true)
    private String nome;
    @Column(nullable=false)
    private boolean ativo=true;
    public Long getId(){ return id; }
    public String getNome(){ return nome; }
    public void setNome(String nome){ this.nome=nome; }
    public boolean isAtivo(){ return ativo; }
    public void setAtivo(boolean ativo){ this.ativo=ativo; }
}
