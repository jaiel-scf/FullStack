
package com.almoxarifado.backend.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.almoxarifado.backend.model.Movimentacao;
import com.almoxarifado.backend.model.ProdutoEstoque;
import com.almoxarifado.backend.repository.ProdutoEstoqueRepository;
import java.math.BigDecimal;
import com.almoxarifado.backend.model.RequisicaoItem;
import com.almoxarifado.backend.repository.MovimentacaoRepository;
import com.almoxarifado.backend.repository.ProdutoRepository;
import com.almoxarifado.backend.repository.RequisicaoItemRepository;

@ExtendWith(MockitoExtension.class)
class MovimentacaoServiceTest {

    @Mock
    private MovimentacaoRepository movimentacaoRepository;

    @Mock
    private ProdutoRepository produtoRepository;

    @Mock
    private RequisicaoItemRepository requisicaoItemRepository;

    @Mock private ProdutoEstoqueRepository saldos;
    @Mock private PermissaoInstitucionalService permissoes;

    @InjectMocks
    private MovimentacaoService movimentacaoService;

    private Movimentacao requisicao;
    private ProdutoEstoque produtoA;
    private ProdutoEstoque produtoB;

    @BeforeEach
    void prepararDados() {
        requisicao = new Movimentacao();
        requisicao.setId(1L);
        requisicao.setTipo("REQUISICAO");
        requisicao.setStatus("AGUARDANDO");

        produtoA = new ProdutoEstoque();
        produtoA.setProdutoId(10L);
        produtoA.setEstoqueId(1L);
        produtoA.setQuantidade(20L);

        produtoB = new ProdutoEstoque();
        produtoB.setProdutoId(10L);
        produtoB.setEstoqueId(2L);
        produtoB.setQuantidade(15L);
    }

    private RequisicaoItem criarItem(
            Long produtoId, Long quantidade) {

        RequisicaoItem item = new RequisicaoItem();
        item.setProdutoId(10L);
        item.setEstoqueId(produtoId == 10L ? 1L : 2L);
        item.setQuantidade(quantidade);
        return item;
    }

    private void prepararRepositorios() {
        when(produtoRepository.buscarPorIdComBloqueio(10L)).thenReturn(Optional.of(new com.almoxarifado.backend.model.Produto()));
        when(movimentacaoRepository.buscarPorIdComBloqueio(1L))
                .thenReturn(Optional.of(requisicao));

        when(requisicaoItemRepository.findByRequisicaoId(1L))
                .thenReturn(List.of(
                        criarItem(10L, 5L),
                        criarItem(20L, 3L)));
    }

    @Test
    void deveAutorizarTodosOsProdutosQuandoHaEstoque() {
        prepararRepositorios();

        when(saldos.bloquearSaldo(10L, 1L))
                .thenReturn(Optional.of(produtoA));

        when(saldos.bloquearSaldo(10L, 2L))
                .thenReturn(Optional.of(produtoB));

        when(movimentacaoRepository.save(any(Movimentacao.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Movimentacao resultado = movimentacaoService.alterarStatus(1L, "AUTORIZADO");

        assertEquals("AUTORIZADO", resultado.getStatus());
        assertEquals(15L, produtoA.getQuantidade());
        assertEquals(12L, produtoB.getQuantidade());

        verify(saldos).saveAll(any());
    }

    @Test
    void naoDeveDescontarNenhumProdutoSeFaltarEstoque() {
        prepararRepositorios();

        produtoB.setQuantidade(1L);

        when(saldos.bloquearSaldo(10L, 1L))
                .thenReturn(Optional.of(produtoA));

        when(saldos.bloquearSaldo(10L, 2L))
                .thenReturn(Optional.of(produtoB));

        RuntimeException erro = assertThrows(
                RuntimeException.class,
                () -> movimentacaoService.alterarStatus(
                        1L, "AUTORIZADO"));

        assertTrue(erro.getMessage().contains("Estoque insuficiente"));

        assertEquals(20L, produtoA.getQuantidade());
        assertEquals(1L, produtoB.getQuantidade());
        assertEquals("AGUARDANDO", requisicao.getStatus());

        verify(saldos, never()).saveAll(any());
        verify(movimentacaoRepository, never()).save(any());
    }

    @Test
    void naoDeveAutorizarNovamenteRequisicaoAutorizada() {
        requisicao.setStatus("AUTORIZADO");

        when(movimentacaoRepository.buscarPorIdComBloqueio(1L))
                .thenReturn(Optional.of(requisicao));

        assertThrows(
                RuntimeException.class,
                () -> movimentacaoService.alterarStatus(
                        1L, "AUTORIZADO"));

        verifyNoInteractions(
                saldos,
                produtoRepository,
                requisicaoItemRepository);

        verify(movimentacaoRepository, never()).save(any());
    }
    @Test
    void entradaDeveAtualizarSomenteEstoqueSelecionado() {
        produtoA.setCustoMedio(new BigDecimal("10.0000"));
        Movimentacao entrada = new Movimentacao();
        entrada.setProdutoId(10L);
        entrada.setEstoqueId(1L);
        entrada.setUsuarioId(7L);
        entrada.setTipo("ENTRADA");
        entrada.setQuantidade(10L);
        entrada.setValorUnitario(new BigDecimal("16.0000"));
        when(produtoRepository.buscarPorIdComBloqueio(10L)).thenReturn(Optional.of(new com.almoxarifado.backend.model.Produto()));
        when(saldos.bloquearSaldo(10L,1L)).thenReturn(Optional.of(produtoA));
        when(movimentacaoRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        movimentacaoService.registrar(entrada);
        assertEquals(30L,produtoA.getQuantidade());
        assertEquals(new BigDecimal("12.0000"),produtoA.getCustoMedio());
        assertEquals(15L,produtoB.getQuantidade());
        verify(permissoes).exigirEstoque(7L,1L);
        verify(saldos,never()).bloquearSaldo(10L,2L);
    }
}
