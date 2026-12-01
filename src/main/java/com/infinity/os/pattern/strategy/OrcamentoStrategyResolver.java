package com.infinity.os.pattern.strategy;

import com.infinity.os.entity.OrderService;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

/** Escolhe a política aplicável à OS (maior prioridade primeiro). */

@Component
public class OrcamentoStrategyResolver {

    private final List<OrcamentoStrategy> strategies;

    public OrcamentoStrategyResolver(List<OrcamentoStrategy> strategies) {
        this.strategies = strategies.stream()
                .sorted(Comparator.comparingInt(OrcamentoStrategy::prioridade).reversed())
                .toList();
    }

    public OrcamentoStrategy resolve(OrderService order) {
        return strategies.stream()
                .filter(s -> s.aplicavel(order))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Nenhuma política de orçamento aplicável (política padrão não registrada)."
                ));
    }
}
