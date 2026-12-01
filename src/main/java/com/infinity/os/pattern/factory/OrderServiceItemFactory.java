package com.infinity.os.pattern.factory;

import com.infinity.os.dto.OrderServiceItemRequestDTO;
import com.infinity.os.entity.OrderService;
import com.infinity.os.entity.OrderServiceItem;
import com.infinity.os.exception.OrderBusinessException;
import com.infinity.os.types.OrderServiceItemType;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Seleciona o Creator pelo tipo do item. Um novo tipo exige apenas um novo Creator. */

@Component
public class OrderServiceItemFactory {

    private final Map<OrderServiceItemType, OrderServiceItemCreator> creators =
            new EnumMap<>(OrderServiceItemType.class);

    public OrderServiceItemFactory(List<OrderServiceItemCreator> creatorList) {
        creatorList.forEach(c -> creators.put(c.tipo(), c));
    }

    public OrderServiceItem criar(OrderService order, OrderServiceItemRequestDTO dto) {
        if (dto.tipo() == null) {
            throw new OrderBusinessException("Tipo do item é obrigatório.");
        }

        OrderServiceItemCreator creator = creators.get(dto.tipo());

        if (creator == null) {
            throw new OrderBusinessException("Tipo de item não suportado: " + dto.tipo());
        }

        return creator.criar(order, dto);
    }
}