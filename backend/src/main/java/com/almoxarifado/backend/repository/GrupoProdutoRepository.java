package com.almoxarifado.backend.repository;

import com.almoxarifado.backend.model.GrupoProduto;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface GrupoProdutoRepository extends JpaRepository<GrupoProduto,Long> {
    List<GrupoProduto> findByEstoqueIdOrderByNomeAsc(Long estoqueId);
    boolean existsByEstoqueIdAndNomeIgnoreCase(Long estoqueId,String nome);
    boolean existsByEstoqueIdAndNomeIgnoreCaseAndIdNot(Long estoqueId,String nome,Long id);
}
