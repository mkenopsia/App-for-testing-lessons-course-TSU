package com.example.demo.products;

import com.example.demo.DishSummaryDTO;
import com.example.demo.FileStorageService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;
    private final FileStorageService fileStorageService;

    /**
     * GET /api/products
     * Получить список продуктов с фильтрацией и пагинацией
     */
    @GetMapping
    public ResponseEntity<Page<ProductDTO>> getProducts(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String cooking,
            @RequestParam(required = false) List<String> flags,
            @RequestParam(defaultValue = "name") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Sort.Direction direction = sort.startsWith("-") ? Sort.Direction.DESC : Sort.Direction.ASC;
        String sortBy = sort.replace("-", "");

        PageRequest pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));

        ProductCategory productCategory = ProductCategory.fromValue(category);
        CookingRequirement cookingRequirement = CookingRequirement.fromValue(cooking);
        List<ProductFlag> productFlags = flags != null ?
                flags.stream().map(ProductFlag::fromValue).toList()
                : List.of();
        Page<ProductDTO> products = productService.findAll(
                search, productCategory, cookingRequirement, productFlags, pageable
        );

        return ResponseEntity.ok(products);
    }

    /**
     * GET /api/products/{id}
     * Получить продукт по ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<ProductDTO> getProduct(@PathVariable String id) {
        return productService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * POST /api/products
     * Создать новый продукт
     */
    @PostMapping
    public ResponseEntity<ProductDTO> createProduct(@RequestBody @Valid ProductCreateDTO dto) {
        ProductDTO created = productService.create(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    /**
     * PUT /api/products/{id}
     * Обновить продукт
     */
    @PutMapping("/{id}")
    public ResponseEntity<ProductDTO> updateProduct(
            @PathVariable String id,
            @RequestBody @Valid ProductUpdateDTO dto
    ) {
        return productService.update(id, dto)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * DELETE /api/products/{id}
     * Удалить продукт
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable String id) {
        try {
            productService.delete(id);
            return ResponseEntity.noContent().build();
        } catch (ProductInUseException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        } catch (ProductNotFoundException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * GET /api/products/categories
     * Получить список категорий
     */
    @GetMapping("/categories")
    public ResponseEntity<List<String>> getCategories() {
        List<String> categories = Arrays.stream(ProductCategory.values())
                .map(ProductCategory::getDisplayName)
                .toList();
        return ResponseEntity.ok(categories);
    }

    /**
     * GET /api/products/{id}/used-in
     * Получить блюда, в которых используется продукт
     */
    @GetMapping("/{id}/used-in")
    public ResponseEntity<List<DishSummaryDTO>> getProductUsage(@PathVariable String id) {
        List<DishSummaryDTO> dishes = productService.findUsedInDishes(id);
        return ResponseEntity.ok(dishes);
    }

    /**
     * POST /api/products/{id}/photos
     * Загрузить фотографии продукта
     */
    @PostMapping(value = "/{id}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> uploadProductPhotos(
            @PathVariable String id,
            @RequestPart("photos") List<MultipartFile> photos
    ) {
        try {
            List<String> urls = productService.uploadPhotos(id, photos);
            productService.addPhotoUrls(id, urls);
            return ResponseEntity.ok(Map.of("urls", urls));
        } catch (ProductNotFoundException e) {
            return ResponseEntity.notFound().build();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * DELETE /api/products/{id}/photos/{filename}
     * Удалить фотографию продукта
     */
    @DeleteMapping("/{id}/photos/{filename}")
    public ResponseEntity<Void> deleteProductPhoto(
            @PathVariable String id,
            @PathVariable String filename
    ) {
        try {
            productService.removePhotoUrl(id, filename);
            fileStorageService.deleteFile("products", id, filename);

            return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
        } catch (ProductNotFoundException e) {
            return ResponseEntity.notFound().build();
        }
    }
}