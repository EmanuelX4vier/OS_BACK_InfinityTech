package com.infinity.os.types;

import com.fasterxml.jackson.annotation.JsonCreator;

/**
 * Ciclo de vida da OS:
 *
 * ABERTO -> EM_ANALISE -> (AGUARDANDO_APROVACAO_FINANCEIRA) -> AGUARDANDO_ORCAMENTO
 *        -> APROVADO | REJEITADO -> EM_ANDAMENTO -> CONCLUIDO
 *
 * AGUARDANDO_APROVACAO_FINANCEIRA: orçamento acima do limite da política (Strategy), aguardando FIN/ADM.
 * AGUARDANDO_ORCAMENTO: orçamento liberado, aguardando a decisão do cliente (ATENDIMENTO/ADM).
 */
public enum OrderStatus {

    ABERTO,
    EM_ANALISE,
    AGUARDANDO_APROVACAO_FINANCEIRA,
    AGUARDANDO_ORCAMENTO,
    APROVADO,
    EM_ANDAMENTO,
    CONCLUIDO,
    REJEITADO,
    CANCELADO;

    @JsonCreator
    public static OrderStatus forValue(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Status não pode ser nulo.");
        }
        for (OrderStatus s : OrderStatus.values()) {
            if (s.name().equalsIgnoreCase(value)) {
                return s;
            }
        }
        throw new IllegalArgumentException(
                "Status inválido: '" + value + "'. Valores aceitos: ABERTO, EM_ANALISE, "
                        + "AGUARDANDO_APROVACAO_FINANCEIRA, AGUARDANDO_ORCAMENTO, APROVADO, "
                        + "EM_ANDAMENTO, CONCLUIDO, REJEITADO, CANCELADO."
        );
    }
}