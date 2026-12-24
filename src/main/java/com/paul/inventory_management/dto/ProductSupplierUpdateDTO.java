package com.paul.inventory_management.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ProductSupplierUpdateDTO(
		
		@Positive(message = "El precio del proveedor debe ser mayor a 0")
		BigDecimal supplierPrice,
		
		String supplierSku,
		
		Integer leadTimeDays

		) {

}
