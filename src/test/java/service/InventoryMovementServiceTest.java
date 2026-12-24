package service;

import static service.TestFixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import com.paul.inventory_management.service.InventoryMovementService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.paul.inventory_management.dto.*;
import com.paul.inventory_management.entity.*;
import com.paul.inventory_management.enums.*;
import com.paul.inventory_management.exception.*;
import com.paul.inventory_management.mapper.*;
import com.paul.inventory_management.repository.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("InventoryMovementService")
class InventoryMovementServiceTest {

    @Mock InventoryMovementRepository inventoryMovementRepository;
    @Mock InventoryMovementMapper inventoryMovementMapper;
    @Mock ProductRepository productRepository;
    @InjectMocks InventoryMovementService service;

    private static InventoryMovement movement(InventoryMovementCreateDTO dto, Product product) {
        return InventoryMovement.builder().movementType(dto.movementType())
                .quantity(dto.quantity()).product(product).build();
    }

    @Nested
    @DisplayName("create")
    class Create {

        final Product product = product();

        private InventoryMovement prepare(InventoryMovementCreateDTO dto) {
            InventoryMovement movement = movement(dto, product);
            when(productRepository.findById(ID)).thenReturn(Optional.of(product));
            when(inventoryMovementMapper.toEntity(dto, product)).thenReturn(movement);
            return movement;
        }

        @ParameterizedTest(name = "{0} de {1}: stock 10 -> {2}")
        @CsvSource({
                "ENTRY,        1, 11",
                "ENTRY,     1000, 1010",
                "RETURN,       3, 13",
                "EXIT,         1,  9",
                "EXIT,        10,  0",
                "ADJUSTMENT,   5, 15",
                "ADJUSTMENT, -10,  0"
        })
        @DisplayName("actualiza stock e historial")
        void appliesMovement(MovementType type, int quantity, int expectedStock) {
            InventoryMovementCreateDTO dto = new InventoryMovementCreateDTO(type, quantity, ID);
            InventoryMovement movement = prepare(dto);
            InventoryMovementResponseDTO expected = movementResponse();
            when(inventoryMovementRepository.save(movement)).thenReturn(movement);
            when(inventoryMovementMapper.toDTO(movement)).thenReturn(expected);

            assertThat(service.create(dto)).isSameAs(expected);

            assertThat(product.getStock()).isEqualTo(expectedStock);
            assertThat(movement.getStockBefore()).isEqualTo(10);
            assertThat(movement.getStockAfter()).isEqualTo(expectedStock);
            assertThat(movement.getUnitCost()).isEqualByComparingTo("50.00");
            verify(productRepository).save(product);
        }

        @ParameterizedTest(name = "{0} de {1}")
        @CsvSource({
                "EXIT,         0",
                "EXIT,        -1",
                "EXIT,        11",
                "ENTRY,        0",
                "ENTRY,       -1",
                "RETURN,       0",
                "RETURN,      -1",
                "ADJUSTMENT,   0",
                "ADJUSTMENT, -11",
                ",             5"
        })
        @DisplayName("rechaza el movimiento sin guardar nada")
        void rejectsInvalidMovement(MovementType type, int quantity) {
            InventoryMovementCreateDTO dto = new InventoryMovementCreateDTO(type, quantity, ID);
            prepare(dto);

            assertThatThrownBy(() -> service.create(dto)).isInstanceOf(BusinessRuleException.class);

            assertThat(product.getStock()).isEqualTo(10);
            verify(productRepository, never()).save(any());
            verifyNoInteractions(inventoryMovementRepository);
        }

        @Test
        void failsWhenProductDoesNotExist() {
            when(productRepository.findById(ID)).thenReturn(Optional.empty());
            InventoryMovementCreateDTO dto = new InventoryMovementCreateDTO(MovementType.ENTRY, 1, ID);

            assertThatThrownBy(() -> service.create(dto)).isInstanceOf(ResourceNotFoundException.class);
            verifyNoInteractions(inventoryMovementMapper, inventoryMovementRepository);
        }
    }

    @Nested
    @DisplayName("consultas")
    class Find {

        final InventoryMovement movement = new InventoryMovement();
        final InventoryMovementResponseDTO expected = movementResponse();

        @Test
        void findsById() {
            when(inventoryMovementRepository.findById(ID)).thenReturn(Optional.of(movement));
            when(inventoryMovementMapper.toDTO(movement)).thenReturn(expected);

            assertThat(service.findById(ID)).isSameAs(expected);
        }

        @Test
        void failsWhenIdDoesNotExist() {
            when(inventoryMovementRepository.findById(MISSING_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.findById(MISSING_ID))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        void findsAll() {
            when(inventoryMovementRepository.findAll()).thenReturn(List.of(movement));
            when(inventoryMovementMapper.toDTO(movement)).thenReturn(expected);

            assertThat(service.findAll()).containsExactly(expected);
        }

        @Test
        void findsByProduct() {
            when(inventoryMovementRepository.findByProduct(ID)).thenReturn(List.of(movement));
            when(inventoryMovementMapper.toDTO(movement)).thenReturn(expected);

            assertThat(service.findByProduct(ID)).containsExactly(expected);
        }

        @Test
        void findsByUser() {
            when(inventoryMovementRepository.findByUser(ID)).thenReturn(List.of(movement));
            when(inventoryMovementMapper.toDTO(movement)).thenReturn(expected);

            assertThat(service.findByUser(ID)).containsExactly(expected);
        }

        @Test
        void returnsEmptyListWithoutMovements() {
            when(inventoryMovementRepository.findByUser(MISSING_ID)).thenReturn(List.of());

            assertThat(service.findByUser(MISSING_ID)).isEmpty();
        }
    }
}