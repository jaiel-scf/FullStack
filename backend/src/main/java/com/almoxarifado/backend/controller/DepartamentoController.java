package com.almoxarifado.backend.controller;
import com.almoxarifado.backend.model.Departamento;
import com.almoxarifado.backend.service.DepartamentoService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@RestController
@RequestMapping("/departamentos")
public class DepartamentoController {
    private final DepartamentoService service;
    private final com.almoxarifado.backend.service.PermissaoInstitucionalService permissoes;
    public DepartamentoController(DepartamentoService service, com.almoxarifado.backend.service.PermissaoInstitucionalService permissoes){ this.service=service; this.permissoes=permissoes; }
    @GetMapping("/acessiveis")
    public List<Departamento> acessiveis(@AuthenticationPrincipal Jwt jwt){
        if(jwt==null || !(jwt.getClaims().get("id") instanceof Number id)) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Sessão inválida");
        var ids=permissoes.consultarAcessos(id.longValue()).departamentos();
        return service.listar().stream().filter(e->e.isAtivo() && ids.contains(e.getId())).toList();
    }
    public record CadastroRequest(String nome){}
    @GetMapping("/listar")
    public List<Departamento> listar(@AuthenticationPrincipal Jwt jwt){ validarAdmin(jwt); return service.listar(); }
    @PostMapping("/registrar")
    @ResponseStatus(HttpStatus.CREATED)
    public Departamento cadastrar(@RequestBody CadastroRequest request,@AuthenticationPrincipal Jwt jwt){
        validarAdmin(jwt); return service.cadastrar(request.nome());
    }
    @PutMapping("/{id}")
    public Departamento editar(@PathVariable Long id,@RequestBody CadastroRequest request,@AuthenticationPrincipal Jwt jwt){
        validarAdmin(jwt); return service.renomear(id,request.nome());
    }
    private void validarAdmin(Jwt jwt){
        if(jwt==null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Usuário não autenticado");
        if(!"admin".equals(jwt.getClaimAsString("perfil"))) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Acesso restrito a administradores");
    }
}
