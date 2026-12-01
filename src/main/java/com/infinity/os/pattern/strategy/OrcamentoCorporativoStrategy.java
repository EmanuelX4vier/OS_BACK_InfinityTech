package com.infinity.os.pattern.strategy;

import com.infinity.os.entity.OrderService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;


@Component
public class OrcamentoCorporativoStrategy implements OrcamentoStrategy {

    public static final String MARCADOR = "[CORPORATIVO]";
    public static final BigDecimal FATOR_DESCONTO = new BigDecimal("0.95");
    public static final BigDecimal LIMITE = new BigDecimal("2000.00");

    @Override
    public String nome() {
        return "CORPORATIVO";
    }

    @Override
    public int prioridade() {
        return 10;
    }

    @Override
    public boolean aplicavel(OrderService order) {
        return OrcamentoStrategy.descricaoContem(order, MARCADOR);
    }

    @Override
    public BigDecimal calcularTotal(BigDecimal subtotalItens) {
        return subtotalItens.multiply(FATOR_DESCONTO).setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public BigDecimal limiteAprovacaoFinanceira() {
        return LIMITE;
    }
}