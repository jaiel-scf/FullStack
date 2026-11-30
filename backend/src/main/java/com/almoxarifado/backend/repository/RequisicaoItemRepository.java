package com.almoxarifado.backend.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.almoxarifado.backend.model.RequisicaoItem;

public interface RequisicaoItemRepository extends JpaRepository<RequisicaoItem, Long> {
    List<RequisicaoItem> findByRequisicaoId(Long requisicaoId);
    List<RequisicaoItem> findByRequisicaoIdIn(List<Long> requisicaoIds);
    @org.springframework.data.jpa.repository.Query("select count(i) from RequisicaoItem i, Movimentacao m where i.requisicaoId=m.id and i.produtoId=:produtoId and m.tipo='REQUISICAO' and m.status='AGUARDANDO'")
    long contarPendentes(@org.springframework.data.repository.query.Param("produtoId") Long produtoId);
}
