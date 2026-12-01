package com.infinity.os.pattern.strategy;

import com.infinity.os.entity.OrderService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Política padrão: sem acréscimo; acima de R$ 500,00 exige aprovação financeira. */
@Component
public class OrcamentoPadraoStrategy implements OrcamentoStrategy {

    public static final BigDecimal LIMITE = new BigDecimal("500.00");

    @Override
    public String nome() {
        return "PADRAO";
    }

    @Override
    public int prioridade() {
        return 0;
    }

    @Override
    public boolean aplicavel(OrderService order) {
        return true;
    }

    @Override
    public BigDecimal calcularTotal(BigDecimal subtotalItens) {
        return subtotalItens.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public BigDecimal limiteAprovacaoFinanceira() {
        return LIMITE;
    }
}
