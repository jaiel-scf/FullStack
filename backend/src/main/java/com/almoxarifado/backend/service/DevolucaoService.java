package com.almoxarifado.backend.service;

import com.almoxarifado.backend.repository.ProdutoEstoqueRepository;
import com.almoxarifado.backend.repository.ProdutoRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.List;
import java.util.Map;

@Service
public class DevolucaoService {
    private final JdbcTemplate jdbc;
    private final ProdutoEstoqueRepository saldos;
    private final ProdutoRepository produtos;
    private final PermissaoInstitucionalService permissoes;
    public DevolucaoService(JdbcTemplate jdbc, ProdutoEstoqueRepository saldos, ProdutoRepository produtos, PermissaoInstitucionalService permissoes) {
        this.jdbc=jdbc; this.saldos=saldos; this.produtos=produtos; this.permissoes=permissoes;
    }
    public record Pedido(Long itemId, Long quantidade, String observacao) {}
    private record Item(Long produtoId, Long estoqueId, Long quantidade, String status) {}
    @Transactional
    public Long registrar(Long usuarioId, Pedido pedido) {
        if(pedido==null || pedido.itemId()==null || pedido.quantidade()==null || pedido.quantidade()<=0 || (pedido.observacao()!=null && pedido.observacao().length()>255))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Dados da devolução inválidos");
        List<Item> itens=jdbc.query("SELECT i.produto_id,i.estoque_id,i.quantidade,m.status FROM requisicao_itens i JOIN movimentacoes m ON m.id=i.requisicao_id WHERE i.id=? AND m.tipo='REQUISICAO' FOR UPDATE OF i,m",
            (r,n)->new Item(r.getLong(1),r.getLong(2),r.getLong(3),r.getString(4)),pedido.itemId());
        if(itens.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Item não encontrado");
        Item item=itens.get(0);
        if(!"FINALIZADO".equals(item.status())) throw new ResponseStatusException(HttpStatus.CONFLICT,"Finalize a entrega antes da devolução");
        permissoes.exigirEstoque(usuarioId,item.estoqueId());
        Long devolvido=jdbc.queryForObject("SELECT COALESCE(SUM(quantidade),0)::bigint FROM devolucoes WHERE requisicao_item_id=?",Long.class,pedido.itemId());
        if(pedido.quantidade()>item.quantidade()-devolvido) throw new ResponseStatusException(HttpStatus.CONFLICT,"Quantidade superior ao saldo devolvível");
        produtos.buscarPorIdComBloqueio(item.produtoId()).filter(p->Boolean.TRUE.equals(p.getAtivo())).orElseThrow(()->new ResponseStatusException(HttpStatus.CONFLICT,"Produto inativo"));
        var saldo=saldos.bloquearSaldo(item.produtoId(),item.estoqueId()).filter(s->s.isAtivo()).orElseThrow(()->new ResponseStatusException(HttpStatus.CONFLICT,"Estoque indisponível"));
        if(saldo.getCustoMedio()==null) throw new ResponseStatusException(HttpStatus.CONFLICT,"Custo médio não informado");
        saldo.setQuantidade(Math.addExact(saldo.getQuantidade(),pedido.quantidade()));
        saldos.save(saldo);
        return jdbc.queryForObject("INSERT INTO devolucoes(requisicao_item_id,usuario_id,quantidade,observacao) VALUES (?,?,?,?) RETURNING id",Long.class,pedido.itemId(),usuarioId,pedido.quantidade(),pedido.observacao());
    }
    @Transactional(readOnly=true)
    public List<Map<String,Object>> listar(){
        return jdbc.queryForList("SELECT d.*,i.produto_id,i.estoque_id,i.requisicao_id FROM devolucoes d JOIN requisicao_itens i ON i.id=d.requisicao_item_id ORDER BY d.id DESC");
    }
}
