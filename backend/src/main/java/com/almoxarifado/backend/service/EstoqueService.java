package com.almoxarifado.backend.service;
import com.almoxarifado.backend.model.Estoque;
import com.almoxarifado.backend.repository.EstoqueRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
public class EstoqueService {
    private final EstoqueRepository repository;
    public EstoqueService(EstoqueRepository repository){ this.repository=repository; }
    public List<Estoque> listar(){ return repository.findAllByOrderByNomeAsc(); }
    @Transactional
    public Estoque cadastrar(String nome){
        nome=validarNome(nome);
        if(repository.existsByNomeIgnoreCase(nome)) throw new ResponseStatusException(HttpStatus.CONFLICT,"Nome já cadastrado");
        Estoque entidade=new Estoque();
        entidade.setNome(nome);
        return repository.save(entidade);
    }
    @Transactional
    public Estoque renomear(Long id,String nome){
        nome=validarNome(nome);
        Estoque entidade=repository.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Cadastro não encontrado"));
        if(repository.existsByNomeIgnoreCaseAndIdNot(nome,id)) throw new ResponseStatusException(HttpStatus.CONFLICT,"Nome já cadastrado");
        entidade.setNome(nome);
        return repository.save(entidade);
    }
    private String validarNome(String nome){
        if(nome==null || nome.strip().isEmpty() || nome.strip().length()>120) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Informe um nome de até 120 caracteres");
        return nome.strip();
    }
}
