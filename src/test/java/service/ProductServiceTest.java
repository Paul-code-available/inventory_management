package service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mockitoSession;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import com.paul.inventory_management.dto.ProductCreateDTO;
import com.paul.inventory_management.dto.ProductResponseDTO;
import com.paul.inventory_management.entity.Category;
import com.paul.inventory_management.entity.Product;
import com.paul.inventory_management.mapper.ProductMapper;
import com.paul.inventory_management.repository.CategoryRepository;
import com.paul.inventory_management.repository.ProductRepository;
import com.paul.inventory_management.service.ProductService;

@ExtendWith(MockitoExtension.class)
public class ProductServiceTest {
	
	@Mock
	ProductRepository productRepository;
	
	@Mock
	CategoryRepository categoryRepository;
	
	@Mock 
	ProductMapper productMapper;
	
	@InjectMocks
	ProductService productService;
	
	@Test
	void createProductShouldCreateProductSuccesfully() {
		System.out.println("My first test");
		
	
		ProductCreateDTO productDTO = new ProductCreateDTO(
			    "SKU-001",
			    "Teclado mecánico",
			    "Logitech",
			    "Teclado mecánico RGB",
			    new BigDecimal("500.00"),
			    new BigDecimal("850.00"),
			    10,
			    2,
			    "https://example.com/teclado.jpg",
			    1L
			);
		
		ProductResponseDTO productResponseDTO = new ProductResponseDTO(
			    1L,
			    "Teclado mecánico",
			    new BigDecimal("850.00"),
			    10,
			    null
			);
		
		Category category = new Category();
		Product product = new Product();
		Product savedProduct = new Product();
		
		Mockito.when(productRepository.existsBySku(productDTO.sku())).thenReturn(false);
		
		Mockito.when(categoryRepository.findById(productDTO.categoryId()))
			.thenReturn(Optional.of(category));
		
		Mockito.when(productMapper.toEntity(productDTO, category)).thenReturn(product);
		
		Mockito.when(productRepository.save(product)).thenReturn(savedProduct);
		
		Mockito.when(productMapper.toDTO(savedProduct)).thenReturn(productResponseDTO);
		
		ProductResponseDTO result = productService.create(productDTO);
		
		assertNotNull(result);
		
		assertEquals("Teclado mecánico", result.name());
		assertEquals(0,new BigDecimal("850.00").compareTo(result.salePrice()));
		assertEquals(10, result.stock());
		
		Mockito.verify(productRepository).save(product);
		
	}

}
