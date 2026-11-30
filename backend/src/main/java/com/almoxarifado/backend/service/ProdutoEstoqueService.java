package com.almoxarifado.backend.service;

import com.almoxarifado.backend.model.*;
import com.almoxarifado.backend.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.*;

@Service
public class ProdutoEstoqueService {
    private final ProdutoEstoqueRepository saldos;
    private final ProdutoRepository produtos;
    private final GrupoProdutoRepository grupos;
    private final PermissaoInstitucionalService permissoes;

    public ProdutoEstoqueService(ProdutoEstoqueRepository saldos,ProdutoRepository produtos,
            GrupoProdutoRepository grupos,PermissaoInstitucionalService permissoes){
        this.saldos=saldos;this.produtos=produtos;this.grupos=grupos;this.permissoes=permissoes;
    }

    public record Item(Long produtoId,Long estoqueId,String nome,String codigo,String descricao,
            String unidadeMedida,Long grupoId,Long quantidade,BigDecimal custoMedio,
            Long estoqueMinimo,String localizacao,boolean ativo){}
    public record Cadastro(Long grupoId,Long estoqueMinimo,String localizacao){}

    @Transactional(readOnly=true)
    public List<Item> listar(Long usuarioId,Long estoqueId,boolean somenteSaldo){
        permissoes.exigirEstoque(usuarioId,estoqueId);
        var registros=somenteSaldo?saldos.findByEstoqueIdAndAtivoTrueAndQuantidadeGreaterThan(estoqueId,0L):saldos.findByEstoqueId(estoqueId);
        Map<Long,Produto> catalogo=new HashMap<>();
        produtos.findAllById(registros.stream().map(ProdutoEstoque::getProdutoId).toList())
            .forEach(p->catalogo.put(p.getId(),p));
        return registros.stream().map(s->montar(s,catalogo.get(s.getProdutoId())))
            .filter(i -> !somenteSaldo || i.ativo())
            .sorted(Comparator.comparing(Item::nome,String.CASE_INSENSITIVE_ORDER)).toList();
    }

    @Transactional
    public Item vincular(Long usuarioId,Long estoqueId,Long produtoId,Cadastro dados){
        permissoes.exigirEstoque(usuarioId,estoqueId);
        Produto produto=produtos.buscarPorIdComBloqueio(produtoId)
            .filter(p->Boolean.TRUE.equals(p.getAtivo()))
            .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Produto ativo não encontrado"));
        var chave=new ProdutoEstoqueId(produtoId,estoqueId);
        if(saldos.existsById(chave)) throw new ResponseStatusException(HttpStatus.CONFLICT,"Produto já vinculado ao estoque");
        ProdutoEstoque saldo=new ProdutoEstoque();
        saldo.setProdutoId(produtoId);
        saldo.setEstoqueId(estoqueId);
        aplicarCadastro(saldo,dados);
        return montar(saldos.save(saldo),produto);
    }

    @Transactional
    public Item editar(Long usuarioId,Long estoqueId,Long produtoId,Cadastro dados){
        permissoes.exigirEstoque(usuarioId,estoqueId);
        Produto produto=produtos.findById(produtoId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Produto não encontrado"));
        ProdutoEstoque saldo=saldos.bloquearSaldo(produtoId,estoqueId)
            .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Vínculo não encontrado"));
        aplicarCadastro(saldo,dados);
        return montar(saldos.save(saldo),produto);
    }

    private void aplicarCadastro(ProdutoEstoque saldo,Cadastro dados){
        if(dados==null || dados.estoqueMinimo()==null || dados.estoqueMinimo()<0 ||
            (dados.localizacao()!=null && dados.localizacao().length()>255))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Dados de estoque inválidos");
        if(dados.grupoId()!=null && grupos.findById(dados.grupoId())
            .filter(g->g.isAtivo() && saldo.getEstoqueId().equals(g.getEstoqueId())).isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Grupo inválido para este estoque");
        saldo.setGrupoId(dados.grupoId());
        saldo.setEstoqueMinimo(dados.estoqueMinimo());
        saldo.setLocalizacao(dados.localizacao());
    }

    private Item montar(ProdutoEstoque s,Produto p){
        return new Item(s.getProdutoId(),s.getEstoqueId(),p.getNome(),p.getCodigo(),p.getDescricao(),
            p.getUnidadeMedida(),s.getGrupoId(),s.getQuantidade(),s.getCustoMedio(),
            s.getEstoqueMinimo(),s.getLocalizacao(),s.isAtivo() && Boolean.TRUE.equals(p.getAtivo()));
    }
}
