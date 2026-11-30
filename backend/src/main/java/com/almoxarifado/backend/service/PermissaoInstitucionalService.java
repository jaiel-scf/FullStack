package com.almoxarifado.backend.service;

import com.almoxarifado.backend.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
public class PermissaoInstitucionalService {
    private final PermissaoInstitucionalRepository permissoes;
    private final EstoqueRepository estoques;
    private final DepartamentoRepository departamentos;
    private final UsuarioRepository usuarios;

    public PermissaoInstitucionalService(PermissaoInstitucionalRepository permissoes,
            EstoqueRepository estoques, DepartamentoRepository departamentos, UsuarioRepository usuarios) {
        this.permissoes=permissoes;
        this.estoques=estoques;
        this.departamentos=departamentos;
        this.usuarios=usuarios;
    }

    public record Vinculos(List<Long> estoques, List<Long> departamentos) {}

    @Transactional(readOnly=true)
    public Vinculos consultar(Long usuarioId) {
        if (!usuarios.existsById(usuarioId)) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Usuário não encontrado");
        return new Vinculos(permissoes.estoques(usuarioId), permissoes.departamentos(usuarioId));
    }

    @Transactional
    public Vinculos atualizar(Long usuarioId, Vinculos request) {
        if (request == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Informe os vínculos");
        if (!permissoes.bloquearUsuario(usuarioId)) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Usuário não encontrado");
        List<Long> e=validarIds(request.estoques());
        List<Long> d=validarIds(request.departamentos());
        for(Long id:e) if(estoques.findById(id).filter(x->x.isAtivo()).isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Estoque inválido ou inativo: "+id);
        for(Long id:d) if(departamentos.findById(id).filter(x->x.isAtivo()).isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Departamento inválido ou inativo: "+id);
        permissoes.substituir(usuarioId,e,d);
        return new Vinculos(e,d);
    }

    @Transactional(readOnly=true)
    public Vinculos consultarAcessos(Long usuarioId) {
        var usuario=usuarios.findById(usuarioId).filter(u->Boolean.TRUE.equals(u.getAtivo()))
            .orElseThrow(()->new ResponseStatusException(HttpStatus.FORBIDDEN,"Usuário inativo ou inválido"));
        if("admin".equals(usuario.getPerfil())) return new Vinculos(
            estoques.findAllByOrderByNomeAsc().stream().filter(x->x.isAtivo()).map(x->x.getId()).toList(),
            departamentos.findAllByOrderByNomeAsc().stream().filter(x->x.isAtivo()).map(x->x.getId()).toList());
        return consultar(usuarioId);
    }

    public void exigirEstoque(Long usuarioId, Long estoqueId) {
        if(estoqueId == null || !consultarAcessos(usuarioId).estoques().contains(estoqueId))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Sem acesso ao estoque");
    }

    public void exigirDepartamento(Long usuarioId, Long departamentoId) {
        if(departamentoId == null || !consultarAcessos(usuarioId).departamentos().contains(departamentoId))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Sem acesso ao departamento");
    }

    private List<Long> validarIds(List<Long> ids) {
        if(ids==null || ids.stream().anyMatch(id->id==null || id<=0))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Informe uma lista válida de identificadores");
        return ids.stream().distinct().sorted().toList();
    }
}
