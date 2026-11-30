package com.almoxarifado.backend.service;

import com.almoxarifado.backend.model.GrupoProduto;
import com.almoxarifado.backend.repository.GrupoProdutoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
public class GrupoProdutoService {
    private final GrupoProdutoRepository repository;
    private final PermissaoInstitucionalService permissoes;
    public GrupoProdutoService(GrupoProdutoRepository repository,PermissaoInstitucionalService permissoes){
        this.repository=repository;this.permissoes=permissoes;
    }
    public List<GrupoProduto> listar(Long usuarioId,Long estoqueId){
        permissoes.exigirEstoque(usuarioId,estoqueId);
        return repository.findByEstoqueIdOrderByNomeAsc(estoqueId);
    }
    @Transactional
    public GrupoProduto salvar(Long usuarioId,Long estoqueId,Long id,String nome){
        permissoes.exigirEstoque(usuarioId,estoqueId);
        if(nome==null || nome.strip().isEmpty() || nome.strip().length()>120)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Informe um nome válido");
        nome=nome.strip();
        GrupoProduto grupo;
        if(id==null){
            if(repository.existsByEstoqueIdAndNomeIgnoreCase(estoqueId,nome))
                throw new ResponseStatusException(HttpStatus.CONFLICT,"Grupo já cadastrado");
            grupo=new GrupoProduto();
            grupo.setEstoqueId(estoqueId);
        }else{
            grupo=repository.findById(id).filter(g->estoqueId.equals(g.getEstoqueId()))
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Grupo não encontrado"));
            if(repository.existsByEstoqueIdAndNomeIgnoreCaseAndIdNot(estoqueId,nome,id))
                throw new ResponseStatusException(HttpStatus.CONFLICT,"Grupo já cadastrado");
        }
        grupo.setNome(nome);
        return repository.save(grupo);
    }
}
