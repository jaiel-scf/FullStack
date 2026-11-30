package com.almoxarifado.backend.controller;

import com.almoxarifado.backend.service.ProdutoEstoqueService;
import com.almoxarifado.backend.service.ProdutoEstoqueService.Item;
import com.almoxarifado.backend.service.ProdutoEstoqueService.Cadastro;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@RestController
@RequestMapping("/estoques/{estoqueId}")
public class ProdutoEstoqueController {
    private final ProdutoEstoqueService service;
    public ProdutoEstoqueController(ProdutoEstoqueService service){this.service=service;}

    @GetMapping("/saldo")
    public List<Item> saldo(@PathVariable Long estoqueId,@AuthenticationPrincipal Jwt jwt){
        return service.listar(usuario(jwt),estoqueId,true);
    }

    @GetMapping("/produtos")
    public List<Item> produtos(@PathVariable Long estoqueId,@AuthenticationPrincipal Jwt jwt){
        return service.listar(usuario(jwt),estoqueId,false);
    }

    @PostMapping("/produtos/{produtoId}")
    @ResponseStatus(HttpStatus.CREATED)
    public Item vincular(@PathVariable Long estoqueId,@PathVariable Long produtoId,
            @RequestBody Cadastro dados,@AuthenticationPrincipal Jwt jwt){
        exigirAdmin(jwt);
        return service.vincular(usuario(jwt),estoqueId,produtoId,dados);
    }

    @PutMapping("/produtos/{produtoId}")
    public Item editar(@PathVariable Long estoqueId,@PathVariable Long produtoId,
            @RequestBody Cadastro dados,@AuthenticationPrincipal Jwt jwt){
        exigirAdmin(jwt);
        return service.editar(usuario(jwt),estoqueId,produtoId,dados);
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
