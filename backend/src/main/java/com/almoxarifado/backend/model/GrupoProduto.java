package com.almoxarifado.backend.model;

import jakarta.persistence.*;

@Entity
@Table(name="grupos_produtos")
public class GrupoProduto {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @Column(name="estoque_id",nullable=false)
    private Long estoqueId;
    @Column(nullable=false,length=120)
    private String nome;
    @Column(nullable=false)
    private boolean ativo=true;
    public Long getId(){return id;}
    public Long getEstoqueId(){return estoqueId;}
    public void setEstoqueId(Long estoqueId){this.estoqueId=estoqueId;}
    public String getNome(){return nome;}
    public void setNome(String nome){this.nome=nome;}
    public boolean isAtivo(){return ativo;}
    public void setAtivo(boolean ativo){this.ativo=ativo;}
}
