package com.infinity.os.pattern.strategy;

import com.infinity.os.entity.OrderService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OrcamentoStrategyTest {

    private final OrcamentoPadraoStrategy padrao = new OrcamentoPadraoStrategy();
    private final OrcamentoPrioritarioStrategy prioritario = new OrcamentoPrioritarioStrategy();
    private final OrcamentoCorporativoStrategy corporativo = new OrcamentoCorporativoStrategy();

    private OrderService os(String descricao) {
        return OrderService.builder().descricao(descricao).build();
    }

    @Test
    void padrao_fronteiraDo500() {
        assertFalse(padrao.exigeAprovacaoFinanceira(new BigDecimal("500.00")));
        assertTrue(padrao.exigeAprovacaoFinanceira(new BigDecimal("500.01")));
    }

    @Test
    void prioritario_aplicaTaxaDeUrgenciaEAlcadaMaior() {
        BigDecimal total = prioritario.calcularTotal(new BigDecimal("900.00"));

        assertEquals(new BigDecimal("990.00"), total);
        assertFalse(prioritario.exigeAprovacaoFinanceira(total));
        assertTrue(prioritario.exigeAprovacaoFinanceira(prioritario.calcularTotal(new BigDecimal("1000.00"))));
    }

    @Test
    void corporativo_aplicaDescontoEAlcadaDe2000() {
        assertEquals(new BigDecimal("1900.00"), corporativo.calcularTotal(new BigDecimal("2000.00")));
        assertFalse(corporativo.exigeAprovacaoFinanceira(new BigDecimal("2000.00")));
        assertTrue(corporativo.exigeAprovacaoFinanceira(new BigDecimal("2000.01")));
    }

    @Test
    void resolver_escolhePorMarcadorEUsaPadraoComoFallback() {
        // Ordem da lista propositalmente embaralhada: quem decide é a prioridade().
        OrcamentoStrategyResolver resolver =
                new OrcamentoStrategyResolver(List.of(padrao, corporativo, prioritario));

        assertSame(prioritario, resolver.resolve(os("[prioritario] urgente")));
        assertSame(corporativo, resolver.resolve(os("[CORPORATIVO] contrato")));
        assertSame(padrao, resolver.resolve(os("Notebook não liga")));
        assertSame(padrao, resolver.resolve(os(null)));
    }

    @Test
    void resolver_semPoliticaPadrao_lancaErro() {
        OrcamentoStrategyResolver resolver = new OrcamentoStrategyResolver(List.of(prioritario));

        assertThrows(IllegalStateException.class, () -> resolver.resolve(os("comum")));
    }
}