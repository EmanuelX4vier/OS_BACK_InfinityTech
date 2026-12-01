package com.infinity.os.pattern.factory;

import com.infinity.os.dto.OrderServiceItemRequestDTO;
import com.infinity.os.entity.OrderService;
import com.infinity.os.entity.OrderServiceItem;
import com.infinity.os.entity.Produ;
import com.infinity.os.exception.ProduNotFoundException;
import com.infinity.os.repository.ProduRepository;
import com.infinity.os.types.OrderServiceItemType;
import org.springframework.stereotype.Component;

/** Exige produto cadastrado; nome e preço de venda vêm do cadastro. */

@Component
public class ProdutoItemCreator extends OrderServiceItemCreator {

    public ProdutoItemCreator(ProduRepository produRepository) {
        super(produRepository);
    }

    @Override
    public OrderServiceItemType tipo() {
        return OrderServiceItemType.PRODUTO;
    }

    @Override
    protected OrderServiceItem criarItem(OrderService order, OrderServiceItemRequestDTO dto) {
        if (dto.codigoProduto() == null || dto.codigoProduto().isBlank()) {
            throw regra("Produto cadastrado é obrigatório para itens do tipo PRODUTO.");
        }

        Produ produ = produRepository.findById(dto.codigoProduto())
                .orElseThrow(ProduNotFoundException::new);

        if (produ.getValorDeVenda() == null) {
            throw regra("Produto não possui preço de venda cadastrado.");
        }

        return montar(order, produ, produ.getNome(), dto.quantidade(), produ.getValorDeVenda());
    }
}