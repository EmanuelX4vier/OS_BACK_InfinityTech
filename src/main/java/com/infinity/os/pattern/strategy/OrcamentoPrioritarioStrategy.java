package com.infinity.os.pattern.strategy;

import com.infinity.os.entity.OrderService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;


@Component
public class OrcamentoPrioritarioStrategy implements OrcamentoStrategy {

    public static final String MARCADOR = "[PRIORITARIO]";
    public static final BigDecimal TAXA_URGENCIA = new BigDecimal("1.10");
    public static final BigDecimal LIMITE = new BigDecimal("1000.00");

    @Override
    public String nome() {
        return "PRIORITARIO";
    }

    @Override
    public int prioridade() {
        return 20;
    }

    @Override
    public boolean aplicavel(OrderService order) {
        return OrcamentoStrategy.descricaoContem(order, MARCADOR);
    }

    @Override
    public BigDecimal calcularTotal(BigDecimal subtotalItens) {
        return subtotalItens.multiply(TAXA_URGENCIA).setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public BigDecimal limiteAprovacaoFinanceira() {
        return LIMITE;
    }
}