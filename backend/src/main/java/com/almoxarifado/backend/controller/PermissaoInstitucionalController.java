package com.almoxarifado.backend.controller;

import com.almoxarifado.backend.service.PermissaoInstitucionalService;
import com.almoxarifado.backend.service.PermissaoInstitucionalService.Vinculos;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/usuarios")
public class PermissaoInstitucionalController {
    private final PermissaoInstitucionalService service;
    public PermissaoInstitucionalController(PermissaoInstitucionalService service){this.service=service;}

    @GetMapping("/{id}/permissoes")
    public Vinculos consultar(@PathVariable Long id,@AuthenticationPrincipal Jwt jwt){
        exigirAdmin(jwt);
        return service.consultar(id);
    }

    @PutMapping("/{id}/permissoes")
    public Vinculos atualizar(@PathVariable Long id,@RequestBody Vinculos request,@AuthenticationPrincipal Jwt jwt){
        exigirAdmin(jwt);
        return service.atualizar(id,request);
    }

    @GetMapping("/me/permissoes")
    public Vinculos minhasPermissoes(@AuthenticationPrincipal Jwt jwt){
        if(jwt==null || !(jwt.getClaims().get("id") instanceof Number id))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Sessão inválida");
        return service.consultarAcessos(id.longValue());
    }

    private void exigirAdmin(Jwt jwt){
        if(jwt==null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Sessão inválida");
        if(!"admin".equals(jwt.getClaimAsString("perfil")))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Acesso restrito a administradores");
    }
}
