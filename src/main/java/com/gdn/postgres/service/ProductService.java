package com.gdn.postgres.service;

import com.gdn.postgres.dto.request.ProductRequest;
import com.gdn.postgres.dto.response.ProductResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface ProductService {

    List<ProductResponse> findAll();

    ProductResponse findById(Long id);

    ProductResponse create(ProductRequest request);

    ProductResponse createWithImage(ProductRequest request, MultipartFile image);

    ProductResponse update(Long id, ProductRequest request);

    ProductResponse updateWithImage(Long id, ProductRequest request, MultipartFile image);

    ProductResponse replaceImage(Long id, MultipartFile image);

    void deleteById(Long id);
}
