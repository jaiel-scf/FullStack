package com.almoxarifado.backend.service;
import com.almoxarifado.backend.model.Departamento;
import com.almoxarifado.backend.repository.DepartamentoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
public class DepartamentoService {
    private final DepartamentoRepository repository;
    public DepartamentoService(DepartamentoRepository repository){ this.repository=repository; }
    public List<Departamento> listar(){ return repository.findAllByOrderByNomeAsc(); }
    @Transactional
    public Departamento cadastrar(String nome){
        nome=validarNome(nome);
        if(repository.existsByNomeIgnoreCase(nome)) throw new ResponseStatusException(HttpStatus.CONFLICT,"Nome já cadastrado");
        Departamento entidade=new Departamento();
        entidade.setNome(nome);
        return repository.save(entidade);
    }
    @Transactional
    public Departamento renomear(Long id,String nome){
        nome=validarNome(nome);
        Departamento entidade=repository.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Cadastro não encontrado"));
        if(repository.existsByNomeIgnoreCaseAndIdNot(nome,id)) throw new ResponseStatusException(HttpStatus.CONFLICT,"Nome já cadastrado");
        entidade.setNome(nome);
        return repository.save(entidade);
    }
    private String validarNome(String nome){
        if(nome==null || nome.strip().isEmpty() || nome.strip().length()>120) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Informe um nome de até 120 caracteres");
        return nome.strip();
    }
}
