package com.infinity.os.pattern.factory;

import com.infinity.os.dto.OrderServiceItemRequestDTO;
import com.infinity.os.entity.OrderService;
import com.infinity.os.entity.OrderServiceItem;
import com.infinity.os.entity.Produ;
import com.infinity.os.exception.OrderBusinessException;
import com.infinity.os.exception.ProduNotFoundException;
import com.infinity.os.repository.ProduRepository;
import com.infinity.os.types.OrderServiceItemType;
import com.infinity.os.types.Status;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OrderServiceItemFactoryTest {

    @Mock private ProduRepository produRepository;

    private OrderServiceItemFactory factory;
    private final OrderService order = OrderService.builder().orderId(1L).build();

    @BeforeEach
    void setUp() {
        factory = new OrderServiceItemFactory(List.of(
                new ProdutoItemCreator(produRepository),
                new ServicoItemCreator(produRepository),
                new MaterialItemCreator(produRepository)));
    }

    private Produ produ(BigDecimal venda) {
        return Produ.builder().codigo("P1").nome("Memória RAM").marca("M")
                .status(Status.DISPONIVEL).valorDeVenda(venda).build();
    }

    @Test
    void produto_usaNomeEPrecoDoCadastro() {
        when(produRepository.findById("P1")).thenReturn(Optional.of(produ(new BigDecimal("150.00"))));

        OrderServiceItem item = factory.criar(order, new OrderServiceItemRequestDTO(
                OrderServiceItemType.PRODUTO, "P1", "outro", 3, new BigDecimal("1.00")));

        assertEquals(OrderServiceItemType.PRODUTO, item.getTipo());
        assertEquals("Memória RAM", item.getDescricao());
        assertEquals(0, new BigDecimal("450.00").compareTo(item.getSubTotal()));
        assertNotNull(item.getProdu());
    }

    @Test
    void produto_semCodigo_lancaRegraDeNegocio() {
        assertThrows(OrderBusinessException.class, () -> factory.criar(order,
                new OrderServiceItemRequestDTO(OrderServiceItemType.PRODUTO, " ", "x", 1, new BigDecimal("1.00"))));
    }

    @Test
    void produto_inexistente_lancaNotFound() {
        when(produRepository.findById("X")).thenReturn(Optional.empty());

        assertThrows(ProduNotFoundException.class, () -> factory.criar(order,
                new OrderServiceItemRequestDTO(OrderServiceItemType.PRODUTO, "X", "x", 1, new BigDecimal("1.00"))));
    }

    @Test
    void produto_semPrecoDeVenda_lancaRegraDeNegocio() {
        when(produRepository.findById("P1")).thenReturn(Optional.of(produ(null)));

        assertThrows(OrderBusinessException.class, () -> factory.criar(order,
                new OrderServiceItemRequestDTO(OrderServiceItemType.PRODUTO, "P1", "x", 1, new BigDecimal("1.00"))));
    }

    @Test
    void servico_usaDadosDoDtoSemProduto() {
        OrderServiceItem item = factory.criar(order, new OrderServiceItemRequestDTO(
                OrderServiceItemType.SERVICO, null, "Formatação", 2, new BigDecimal("40.00")));

        assertEquals(OrderServiceItemType.SERVICO, item.getTipo());
        assertEquals("Formatação", item.getDescricao());
        assertNull(item.getProdu());
        assertEquals(0, new BigDecimal("80.00").compareTo(item.getSubTotal()));
    }

    @Test
    void material_comProdutoVinculadoOpcional_mantemValorDoDto() {
        when(produRepository.findById("P1")).thenReturn(Optional.of(produ(new BigDecimal("999.00"))));

        OrderServiceItem item = factory.criar(order, new OrderServiceItemRequestDTO(
                OrderServiceItemType.MATERIAL, "P1", "Pasta térmica", 1, new BigDecimal("15.00")));

        assertEquals(OrderServiceItemType.MATERIAL, item.getTipo());
        assertEquals("Pasta térmica", item.getDescricao());
        assertEquals(0, new BigDecimal("15.00").compareTo(item.getValorUnitario()));
        assertNotNull(item.getProdu());
    }

    @Test
    void tipoNulo_lancaRegraDeNegocio() {
        assertThrows(OrderBusinessException.class, () -> factory.criar(order,
                new OrderServiceItemRequestDTO(null, null, "x", 1, new BigDecimal("1.00"))));
    }
}
