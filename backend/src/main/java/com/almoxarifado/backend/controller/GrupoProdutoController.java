package com.almoxarifado.backend.controller;

import com.almoxarifado.backend.model.GrupoProduto;
import com.almoxarifado.backend.service.GrupoProdutoService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@RestController
@RequestMapping("/estoques/{estoqueId}/grupos")
public class GrupoProdutoController {
    private final GrupoProdutoService service;
    public GrupoProdutoController(GrupoProdutoService service){this.service=service;}
    public record GrupoRequest(String nome){}
    @GetMapping
    public List<GrupoProduto> listar(@PathVariable Long estoqueId,@AuthenticationPrincipal Jwt jwt){
        return service.listar(usuario(jwt),estoqueId);
    }
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GrupoProduto cadastrar(@PathVariable Long estoqueId,@RequestBody GrupoRequest request,@AuthenticationPrincipal Jwt jwt){
        exigirAdmin(jwt);
        return service.salvar(usuario(jwt),estoqueId,null,request.nome());
    }
    @PutMapping("/{id}")
    public GrupoProduto editar(@PathVariable Long estoqueId,@PathVariable Long id,@RequestBody GrupoRequest request,@AuthenticationPrincipal Jwt jwt){
        exigirAdmin(jwt);
        return service.salvar(usuario(jwt),estoqueId,id,request.nome());
    }
    private Long usuario(Jwt jwt){
        if(jwt==null || !(jwt.getClaims().get("id") instanceof Number id))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Sessão inválida");
        return id.longValue();
    }
    private void exigirAdmin(Jwt jwt){
        usuario(jwt);
        if(!"admin".equals(jwt.getClaimAsString("perfil")))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Acesso restrito a administradores");
    }
}
