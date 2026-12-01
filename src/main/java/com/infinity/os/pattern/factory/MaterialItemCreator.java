package com.infinity.os.pattern.factory;

import com.infinity.os.dto.OrderServiceItemRequestDTO;
import com.infinity.os.entity.OrderService;
import com.infinity.os.entity.OrderServiceItem;
import com.infinity.os.repository.ProduRepository;
import com.infinity.os.types.OrderServiceItemType;
import org.springframework.stereotype.Component;

/** Descrição e valor informados no DTO; produto vinculado é opcional. */

@Component
public class MaterialItemCreator extends OrderServiceItemCreator {

    public MaterialItemCreator(ProduRepository produRepository) {
        super(produRepository);
    }

    @Override
    public OrderServiceItemType tipo() {
        return OrderServiceItemType.MATERIAL;
    }

    @Override
    protected OrderServiceItem criarItem(OrderService order, OrderServiceItemRequestDTO dto) {
        return montar(order, buscarProdutoOpcional(dto.codigoProduto()),
                dto.descricao(), dto.quantidade(), dto.valorUnitario());
    }
}