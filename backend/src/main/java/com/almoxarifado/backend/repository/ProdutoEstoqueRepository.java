package com.almoxarifado.backend.repository;

import com.almoxarifado.backend.model.ProdutoEstoque;
import com.almoxarifado.backend.model.ProdutoEstoqueId;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

public interface ProdutoEstoqueRepository extends JpaRepository<ProdutoEstoque,ProdutoEstoqueId> {
    List<ProdutoEstoque> findByEstoqueId(Long estoqueId);
    List<ProdutoEstoque> findByEstoqueIdAndAtivoTrueAndQuantidadeGreaterThan(Long estoqueId,Long quantidade);
    boolean existsByProdutoIdAndQuantidadeGreaterThan(Long produtoId,Long quantidade);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from ProdutoEstoque p where p.produtoId=:produtoId and p.estoqueId=:estoqueId")
    Optional<ProdutoEstoque> bloquearSaldo(@Param("produtoId") Long produtoId,@Param("estoqueId") Long estoqueId);
}
