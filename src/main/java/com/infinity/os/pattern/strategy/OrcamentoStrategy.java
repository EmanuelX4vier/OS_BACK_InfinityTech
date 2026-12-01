package com.infinity.os.pattern.strategy;

import com.infinity.os.entity.OrderService;

import java.math.BigDecimal;

/**
 * Novas políticas são adicionadas criando um @Component que implemente esta interface,
 * sem alterar OrderServiceManagerImpl.
 */
public interface OrcamentoStrategy {

    String nome();

    /** Maior prioridade é avaliada primeiro. A política padrão usa 0 e sempre se aplica. */
    int prioridade();

    boolean aplicavel(OrderService order);

    /** Total final do orçamento a partir da soma dos subtotais dos itens. */
    BigDecimal calcularTotal(BigDecimal subtotalItens);

    /** Total acima deste valor exige aprovação financeira. Igual ao limite não exige. */
    BigDecimal limiteAprovacaoFinanceira();

    default boolean exigeAprovacaoFinanceira(BigDecimal total) {
        return total.compareTo(limiteAprovacaoFinanceira()) > 0;
    }

    static boolean descricaoContem(OrderService order, String marcador) {
        return order != null
                && order.getDescricao() != null
                && order.getDescricao().toUpperCase().contains(marcador);
    }
}
