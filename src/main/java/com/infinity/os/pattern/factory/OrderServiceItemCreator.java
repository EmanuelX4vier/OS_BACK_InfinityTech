package com.infinity.os.pattern.factory;

import com.infinity.os.dto.OrderServiceItemRequestDTO;
import com.infinity.os.entity.OrderService;
import com.infinity.os.entity.OrderServiceItem;
import com.infinity.os.entity.Produ;
import com.infinity.os.exception.OrderBusinessException;
import com.infinity.os.exception.ProduNotFoundException;
import com.infinity.os.repository.ProduRepository;
import com.infinity.os.types.OrderServiceItemType;

import java.math.BigDecimal;

/**
 * Cada subclasse implementa criarItem(...) e produz o OrderServiceItem do seu tipo.
 */

public abstract class OrderServiceItemCreator {

    protected final ProduRepository produRepository;

    protected OrderServiceItemCreator(ProduRepository produRepository) {
        this.produRepository = produRepository;
    }

    public abstract OrderServiceItemType tipo();

    /** Factory method. */
    protected abstract OrderServiceItem criarItem(OrderService order, OrderServiceItemRequestDTO dto);

    public final OrderServiceItem criar(OrderService order, OrderServiceItemRequestDTO dto) {
        return criarItem(order, dto);
    }

    /** Produto vinculado opcional (SERVICO e MATERIAL); se informado, precisa existir. */
    protected Produ buscarProdutoOpcional(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            return null;
        }
        return produRepository.findById(codigo).orElseThrow(ProduNotFoundException::new);
    }

    protected OrderServiceItem montar(OrderService order, Produ produ, String descricao,
                                      Integer quantidade, BigDecimal valorUnitario) {
        return OrderServiceItem.builder()
                .orderService(order)
                .produ(produ)
                .descricao(descricao)
                .tipo(tipo())
                .quantidade(quantidade)
                .valorUnitario(valorUnitario)
                .subTotal(valorUnitario.multiply(BigDecimal.valueOf(quantidade)))
                .build();
    }

    protected static OrderBusinessException regra(String mensagem) {
        return new OrderBusinessException(mensagem);
    }
}