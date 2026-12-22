package service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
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

import com.paul.inventory_management.dto.CategoryResponseDTO;
import com.paul.inventory_management.dto.ProductCreateDTO;
import com.paul.inventory_management.dto.ProductResponseDTO;
import com.paul.inventory_management.dto.ProductUpdateDTO;
import com.paul.inventory_management.entity.Category;
import com.paul.inventory_management.entity.Product;
import com.paul.inventory_management.exception.BusinessRuleException;
import com.paul.inventory_management.exception.ResourceNotFoundException;
import com.paul.inventory_management.mapper.ProductMapper;
import com.paul.inventory_management.repository.CategoryRepository;
import com.paul.inventory_management.repository.ProductRepository;
import com.paul.inventory_management.service.ProductService;
import com.sun.source.tree.ModuleTree.ModuleKind;

@ExtendWith(MockitoExtension.class)
public class ProductServiceTest {
	
	@Mock
	ProductRepository productRepository;
	
	@Mock
	CategoryRepository categoryRepository;
	
	@Mock 
	ProductMapper productMapper;
	
	@Mock
	BusinessRuleException businesRuleException;
	
	@Mock
	ResourceNotFoundException resourceNotFoundException;
	
	@InjectMocks
	ProductService productService;
	
	@Test 
	void updateProductShouldUpdateSuccesfully() {
		
		ProductUpdateDTO productDTO = new ProductUpdateDTO(
		        "SKU-001",
		        "Producto ejemplo",
		        "Marca",
		        "Descripción del producto",
		        new BigDecimal("100.00"),
		        new BigDecimal("150.00"),
		        10,
		        5,
		        "https://ejemplo.com/imagen.jpg",
		        1L
		);

		ProductResponseDTO productResponse = new ProductResponseDTO(
		        1L,
		        "Producto ejemplo",
		        new BigDecimal("150.00"),
		        10,
		        new CategoryResponseDTO(
				        1L,
				        "Categoría ejemplo",
				        "Descripción de la categoría"
				)
		);
		
		Long id = 1L;
		
		Category category = new Category();
		category.setId(1L);

		Product product = new Product();
		product.setId(id);
		product.setSku("SKU-OLD");
		product.setName("Producto anterior");
		
		Mockito.when(productRepository.findById(id)).thenReturn(Optional.of(product));
		
		Mockito.when(productRepository.existsBySkuAndIdNot(productDTO.sku(), id)).thenReturn(false);
		
		Mockito.when(categoryRepository.findById(productDTO.categoryId())).thenReturn(Optional.of(category));
		
		Mockito.when(productRepository.save(product)).thenReturn(product);
		
		Mockito.when(productMapper.toDTO(product)).thenReturn(productResponse);
		
		ProductResponseDTO result = productService.update(id, productDTO);
		
		assertNotNull(result);
		
		assertEquals(productDTO.sku(), product.getSku());
		assertEquals(productDTO.name(), product.getName());
		assertEquals(productDTO.categoryId(), product.getCategory().getId());
	
		assertEquals(productResponse, result);	
		
		Mockito.verify(categoryRepository).findById(productDTO.categoryId());
		Mockito.verify(productRepository).save(product);
		
		
	}
	
	
	@Test
	void createProductWithCategoryNotFound() {
		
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
		
		Mockito.when(categoryRepository.findById(productDTO.categoryId()))
		.thenReturn(Optional.empty());
		
		ResourceNotFoundException exception = assertThrows(
				ResourceNotFoundException.class, 
				() -> productService.create(productDTO)
				);
		
		assertEquals("Category not found with id " + productDTO.categoryId(), exception.getMessage());
		
		Mockito.verify(productRepository, Mockito.never())
	       .save(Mockito.any(Product.class));
		
		
	}
	
	@Test
	void createProductWithDuplicatedSku() {
		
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
		
		Mockito.when(productRepository.existsBySku(productDTO.sku())).thenReturn(true);
		
		BusinessRuleException exception = assertThrows(
				BusinessRuleException.class,
				() -> productService.create(productDTO)
				);
		
		assertEquals("Already exists a product with SKU " + productDTO.sku(), exception.getMessage());
		
		Mockito.verify(productRepository, Mockito.never())
	       .save(Mockito.any(Product.class));
		
	}
	
	@Test
	void createProductShouldCreateProductSuccesfully() {
		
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
