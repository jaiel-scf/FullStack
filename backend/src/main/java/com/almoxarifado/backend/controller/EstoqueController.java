package com.almoxarifado.backend.controller;
import com.almoxarifado.backend.model.Estoque;
import com.almoxarifado.backend.service.EstoqueService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@RestController
@RequestMapping("/estoques")
public class EstoqueController {
    private final EstoqueService service;
    public EstoqueController(EstoqueService service){ this.service=service; }
    public record CadastroRequest(String nome){}
    @GetMapping("/listar")
    public List<Estoque> listar(@AuthenticationPrincipal Jwt jwt){ validarAdmin(jwt); return service.listar(); }
    @PostMapping("/registrar")
    @ResponseStatus(HttpStatus.CREATED)
    public Estoque cadastrar(@RequestBody CadastroRequest request,@AuthenticationPrincipal Jwt jwt){
        validarAdmin(jwt); return service.cadastrar(request.nome());
    }
    @PutMapping("/{id}")
    public Estoque editar(@PathVariable Long id,@RequestBody CadastroRequest request,@AuthenticationPrincipal Jwt jwt){
        validarAdmin(jwt); return service.renomear(id,request.nome());
    }
    private void validarAdmin(Jwt jwt){
        if(jwt==null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Usuário não autenticado");
        if(!"admin".equals(jwt.getClaimAsString("perfil"))) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Acesso restrito a administradores");
    }
}
