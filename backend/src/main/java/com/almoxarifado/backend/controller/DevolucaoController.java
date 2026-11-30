package com.almoxarifado.backend.controller;
import com.almoxarifado.backend.service.DevolucaoService;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/devolucoes")
public class DevolucaoController {
    private final DevolucaoService service;
    public DevolucaoController(DevolucaoService service){this.service=service;}
    private Long admin(Jwt jwt){
        if(jwt==null || !(jwt.getClaims().get("id") instanceof Number id)) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        if(!"admin".equals(jwt.getClaimAsString("perfil"))) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return id.longValue();
    }
    @GetMapping("/listar")
    public List<Map<String,Object>> listar(@AuthenticationPrincipal Jwt jwt){admin(jwt);return service.listar();}
    @PostMapping("/registrar")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String,Long> registrar(@AuthenticationPrincipal Jwt jwt,@RequestBody DevolucaoService.Pedido pedido){return Map.of("id",service.registrar(admin(jwt),pedido));}
}
