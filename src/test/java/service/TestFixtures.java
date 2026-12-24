package service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;

import com.paul.inventory_management.dto.*;
import com.paul.inventory_management.entity.*;
import com.paul.inventory_management.enums.*;

/** Datos de prueba compartidos. Cada llamada devuelve una instancia nueva. */
final class TestFixtures {

    static final Long ID = 1L;
    static final Long MISSING_ID = 99L;

    private TestFixtures() {
    }

    static Role role() {
        return Role.builder().id(ID).name("ADMIN").description("Administrador").build();
    }

    static AppUser user() {
        return AppUser.builder().id(ID).firstName("Ana").lastName("Ruiz")
                .email("ana@mail.com").phone("6121111111").password("secret123")
                .status(Status.ACTIVE).role(role()).build();
    }

    static Category category() {
        return Category.builder().id(ID).name("Herramientas").description("Manuales")
                .status(Status.ACTIVE).products(new ArrayList<>()).build();
    }

    static Product product() {
        return Product.builder().id(ID).sku("SKU-1").name("Martillo").brand("Truper")
                .purchasePrice(new BigDecimal("50.00")).salePrice(new BigDecimal("80.00"))
                .stock(10).minimumStock(2).status(Status.ACTIVE).category(category()).build();
    }

    static Supplier supplier() {
        return Supplier.builder().id(ID).companyName("ACME").contactName("Luis")
                .email("ventas@acme.com").phone("6122222222").taxId("RFC-1")
                .address("Centro").status(Status.ACTIVE).build();
    }

    static ProductSupplier productSupplier() {
        return ProductSupplier.builder().id(ID).supplierPrice(new BigDecimal("45.00"))
                .supplierSku("1001").leadTimeDays(3)
                .product(product()).supplier(supplier()).build();
    }

    static RoleResponseDTO roleResponse() {
        return new RoleResponseDTO(ID, "ADMIN");
    }

    static AppUserResponseDTO userResponse() {
        return new AppUserResponseDTO(ID, "Ana", "Ruiz", "ana@mail.com", "6121111111", roleResponse());
    }

    static CategoryResponseDTO categoryResponse() {
        return new CategoryResponseDTO(ID, "Herramientas", "Manuales");
    }

    static ProductResponseDTO productResponse() {
        return new ProductResponseDTO(ID, "Martillo", new BigDecimal("80.00"), 10, categoryResponse());
    }

    static SupplierResponseDTO supplierResponse() {
        return new SupplierResponseDTO(ID, "ACME", "Luis", "ventas@acme.com", "RFC-1");
    }

    static ProductSupplierResponseDTO productSupplierResponse() {
        return new ProductSupplierResponseDTO(ID, new BigDecimal("45.00"), 3,
                productResponse(), supplierResponse());
    }

    static InventoryMovementResponseDTO movementResponse() {
        return new InventoryMovementResponseDTO(ID, MovementType.ENTRY, 5, 10, 15,
                LocalDateTime.of(2026, 1, 1, 12, 0), productResponse());
    }
}
