package lk.serendib.foodservice.service;

import lk.serendib.foodservice.domain.Product;
import lk.serendib.foodservice.domain.ProductCategory;
import lk.serendib.foodservice.dto.CreateProductRequest;
import lk.serendib.foodservice.dto.ProductDto;
import lk.serendib.foodservice.exception.DuplicateResourceException;
import lk.serendib.foodservice.exception.ResourceNotFoundException;
import lk.serendib.foodservice.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public Page<ProductDto> searchCatalog(ProductCategory category, String search, Pageable pageable) {
        String normalizedSearch = (search == null || search.isBlank()) ? null : search.trim();
        return productRepository.searchActiveProducts(category, normalizedSearch, pageable)
                .map(ProductDto::from);
    }

    public ProductDto getProduct(Long id) {
        return ProductDto.from(findProductEntity(id));
    }

    public Product findProductEntity(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
    }

    @Transactional
    public ProductDto createProduct(CreateProductRequest request) {
        String normalizedSku = request.sku().trim().toUpperCase();
        if (productRepository.existsBySku(normalizedSku)) {
            throw new DuplicateResourceException("Product already exists with SKU: " + normalizedSku);
        }

        Product product = new Product(
                normalizedSku,
                request.name().trim(),
                request.category(),
                request.unit().trim(),
                request.unitPriceLkr(),
                request.perishable(),
                request.description()
        );
        return ProductDto.from(productRepository.save(product));
    }
}
