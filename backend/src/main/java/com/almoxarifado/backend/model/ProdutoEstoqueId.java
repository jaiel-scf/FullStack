package com.almoxarifado.backend.model;

import java.io.Serializable;
import java.util.Objects;

public class ProdutoEstoqueId implements Serializable {
    private Long produtoId;
    private Long estoqueId;
    public ProdutoEstoqueId(){}
    public ProdutoEstoqueId(Long produtoId,Long estoqueId){this.produtoId=produtoId;this.estoqueId=estoqueId;}
    @Override public boolean equals(Object obj){
        return obj instanceof ProdutoEstoqueId other && Objects.equals(produtoId,other.produtoId) && Objects.equals(estoqueId,other.estoqueId);
    }
    @Override public int hashCode(){return Objects.hash(produtoId,estoqueId);}
}
