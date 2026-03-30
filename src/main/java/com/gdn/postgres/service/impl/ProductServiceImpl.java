package com.gdn.postgres.service.impl;

import com.gdn.postgres.dto.event.ProductCreatedEvent;
import com.gdn.postgres.dto.request.ProductRequest;
import com.gdn.postgres.dto.response.ProductResponse;
import com.gdn.postgres.entity.Product;
import com.gdn.postgres.exception.ResourceNotFoundException;
import com.gdn.postgres.repository.ProductRepository;
import com.gdn.postgres.service.ProductService;
import com.gdn.postgres.service.kafka.ProductEventPublisher;
import com.gdn.postgres.service.storage.StorageService;
import com.gdn.postgres.util.ImageValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final StorageService storageService;
    private final ProductEventPublisher productEventPublisher;

    @Value("${storage.product-image.folder:products}")
    private String imageFolder;

    @Override
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = "productList", key = "'all'")
    public List<ProductResponse> findAll() {
        log.info("CACHE MISS — findAll() hitting database");
        return productRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = "productById", key = "#id")
    public ProductResponse findById(Long id) {
        log.info("CACHE MISS — findById({}) hitting database", id);
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
        return toResponse(product);
    }

    @Override
    @Transactional
    @Caching(
            put = @CachePut(cacheNames = "productById", key = "#result.id"),
            evict = @CacheEvict(cacheNames = "productList", key = "'all'")
    )
    public ProductResponse create(ProductRequest request) {
        Product product = toEntity(request);
        product = productRepository.save(product);
        productEventPublisher.publishProductCreated(toEvent(product));
        return toResponse(product);
    }

    @Override
    @Transactional
    @Caching(
            put = @CachePut(cacheNames = "productById", key = "#result.id"),
            evict = @CacheEvict(cacheNames = "productList", key = "'all'")
    )
    public ProductResponse createWithImage(ProductRequest request, MultipartFile image) {
        String imageUrl = uploadImage(image);
        Product product = toEntity(request);
        product.setImage(imageUrl);
        product = productRepository.save(product);
        productEventPublisher.publishProductCreated(toEvent(product));
        return toResponse(product);
    }

    @Override
    @Transactional
    @Caching(
            put = @CachePut(cacheNames = "productById", key = "#id"),
            evict = @CacheEvict(cacheNames = "productList", key = "'all'")
    )
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
        updateEntityFromRequest(product, request);
        product = productRepository.save(product);
        return toResponse(product);
    }

    @Override
    @Transactional
    @Caching(
            put = @CachePut(cacheNames = "productById", key = "#id"),
            evict = @CacheEvict(cacheNames = "productList", key = "'all'")
    )
    public ProductResponse updateWithImage(Long id, ProductRequest request, MultipartFile image) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));

        if (image != null && !image.isEmpty()) {
            deleteOldImage(product.getImage());
            String newImageUrl = uploadImage(image);
            product.setImage(newImageUrl);
        }

        updateEntityFromRequest(product, request);
        product = productRepository.save(product);
        return toResponse(product);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = "productById", key = "#id"),
            @CacheEvict(cacheNames = "productList", key = "'all'")
    })
    public void deleteById(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
        deleteOldImage(product.getImage());
        productRepository.delete(product);
    }

    @Override
    @Transactional
    @Caching(
            put = @CachePut(cacheNames = "productById", key = "#id"),
            evict = @CacheEvict(cacheNames = "productList", key = "'all'")
    )
    public ProductResponse replaceImage(Long id, MultipartFile image) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
        deleteOldImage(product.getImage());
        String newImageUrl = uploadImage(image);
        product.setImage(newImageUrl);
        product = productRepository.save(product);
        return toResponse(product);
    }

    private String uploadImage(MultipartFile image) {
        ImageValidator.validate(image);
        return storageService.upload(image, imageFolder);
    }

    private void deleteOldImage(String imageUrl) {
        if (imageUrl != null && !imageUrl.isBlank()) {
            storageService.delete(imageUrl);
        }
    }

    private Product toEntity(ProductRequest request) {
        return Product.builder()
                .name(request.getName())
                .price(request.getPrice())
                .stock(request.getStock())
                .image(request.getImage())
                .build();
    }

    private void updateEntityFromRequest(Product product, ProductRequest request) {
        product.setName(request.getName());
        product.setPrice(request.getPrice());
        product.setStock(request.getStock());
    }

    private ProductResponse toResponse(Product product) {
        return ProductResponse.builder()
                .id(product.getId())
                .name(product.getName())
                .price(product.getPrice())
                .stock(product.getStock())
                .image(product.getImage())
                .createdAt(product.getCreatedAt())
                .updatedAt(product.getUpdatedAt())
                .build();
    }

    // Add the mapping helper:
    private ProductCreatedEvent toEvent(Product product) {
        return ProductCreatedEvent.builder()
                .id(product.getId())
                .name(product.getName())
                .price(product.getPrice())
                .stock(product.getStock())
                .image(product.getImage())
                .createdAt(product.getCreatedAt())
                .build();
    }
}
