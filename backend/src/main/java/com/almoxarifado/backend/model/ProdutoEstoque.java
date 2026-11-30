package com.almoxarifado.backend.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name="produto_estoques")
@IdClass(ProdutoEstoqueId.class)
public class ProdutoEstoque {
    @Id @Column(name="produto_id") private Long produtoId;
    @Id @Column(name="estoque_id") private Long estoqueId;
    @Column(name="grupo_id") private Long grupoId;
    @Column(nullable=false) private Long quantidade=0L;
    @Column(name="custo_medio",precision=14,scale=4) private BigDecimal custoMedio;
    @Column(name="estoque_minimo",nullable=false) private Long estoqueMinimo=0L;
    private String localizacao;
    @Column(nullable=false) private boolean ativo=true;
    public Long getProdutoId(){return produtoId;}
    public void setProdutoId(Long v){produtoId=v;}
    public Long getEstoqueId(){return estoqueId;}
    public void setEstoqueId(Long v){estoqueId=v;}
    public Long getGrupoId(){return grupoId;}
    public void setGrupoId(Long v){grupoId=v;}
    public Long getQuantidade(){return quantidade;}
    public void setQuantidade(Long v){quantidade=v;}
    public BigDecimal getCustoMedio(){return custoMedio;}
    public void setCustoMedio(BigDecimal v){custoMedio=v;}
    public Long getEstoqueMinimo(){return estoqueMinimo;}
    public void setEstoqueMinimo(Long v){estoqueMinimo=v;}
    public String getLocalizacao(){return localizacao;}
    public void setLocalizacao(String v){localizacao=v;}
    public boolean isAtivo(){return ativo;}
    public void setAtivo(boolean v){ativo=v;}
}
