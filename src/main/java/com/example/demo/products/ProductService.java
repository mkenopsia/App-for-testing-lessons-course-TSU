package com.example.demo.products;

import com.example.demo.DishSummaryDTO;
import com.example.demo.FileStorageService;
import com.example.demo.dishes.Dish;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;
     private final FileStorageService fileStorageService;

    /**
     * Получить все продукты с фильтрацией и пагинацией
     */
    public Page<ProductDTO> findAll(
            String search,
            ProductCategory category,
            CookingRequirement cooking,
            List<ProductFlag> flags,
            Pageable pageable
    ) {
        Specification<Product> spec = Specification.unrestricted();

        if (search != null && !search.isBlank()) {
            spec = spec.and((root, query, cb) ->
                    cb.like(cb.lower(root.get("name")), "%" + search.toLowerCase() + "%")
            );
        }

        if (category != null) {
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.get("category"), category)
            );
        }

        if (cooking != null) {
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.get("cooking"), cooking)
            );
        }

        if (flags != null && !flags.isEmpty()) {
            spec = spec.and((root, query, cb) -> {
                Predicate[] predicates = flags.stream()
                        .map(flag -> cb.isMember(flag, root.get("flags")))
                        .toArray(Predicate[]::new);
                return cb.or(predicates);
            });
        }

        return productRepository.findAll(spec, pageable)
                .map(ProductDTO::fromEntity);
    }

    /**
     * Получить продукт по ID
     */
    public Optional<ProductDTO> findById(String id) {
        return productRepository.findById(id)
                .map(ProductDTO::fromEntity);
    }

    /**
     * Создать продукт
     */
    @Transactional
    public ProductDTO create(ProductCreateDTO dto) {
        Product product = dto.toEntity();
        Product saved = productRepository.save(product);
        return ProductDTO.fromEntity(saved);
    }

    /**
     * Обновить продукт
     */
    @Transactional
    public Optional<ProductDTO> update(String id, ProductUpdateDTO dto) {
        return productRepository.findById(id)
                .map(product -> {
                    if (dto.name() != null) product.setName(dto.name());
                    if (dto.category() != null) product.setCategory(dto.category());
                    if (dto.cooking() != null) product.setCooking(dto.cooking());
                    if (dto.calories() != null) product.setCalories(dto.calories());
                    if (dto.protein() != null) product.setProtein(dto.protein());
                    if (dto.fat() != null) product.setFat(dto.fat());
                    if (dto.carbs() != null) product.setCarbs(dto.carbs());
                    if (dto.description() != null) product.setDescription(dto.description());
                    if (dto.flags() != null) product.setFlags(dto.flags());

                    Product updated = productRepository.save(product);
                    return ProductDTO.fromEntity(updated);
                });
    }

    /**
     * Удалить продукт
     */
    @Transactional
    public void delete(String id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));

        // Проверка: используется ли продукт в блюдах
        List<Dish> usedInDishes = productRepository.findByCompositionProductId(id);
        if (!usedInDishes.isEmpty()) {
            throw new ProductInUseException(id, usedInDishes);
        }

         if (product.getPhotos() != null) {
             fileStorageService.deleteAllFiles("products", id);
         }

        productRepository.delete(product);
    }

    /**
     * Проверить существует ли продукт
     */
    public boolean existsById(String id) {
        return productRepository.existsById(id);
    }

    /**
     * Найти блюда, в которых используется продукт
     */
    public List<DishSummaryDTO> findUsedInDishes(String productId) {
        List<Dish> dishes = productRepository.findByCompositionProductId(productId);
        return dishes.stream()
                .map(dish -> new DishSummaryDTO(dish.getId(), dish.getName()))
                .toList();
    }

    /**
     * Добавить URL фотографий к продукту
     */
    @Transactional
    public ProductDTO addPhotoUrls(String productId, List<String> photoUrls) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ProductNotFoundException(productId));

        if (product.getPhotos() == null) {
            product.setPhotos(new ArrayList<>());
        }
        product.getPhotos().addAll(photoUrls);

        Product updated = productRepository.save(product);
        return ProductDTO.fromEntity(updated);
    }

    /**
     * Удалить URL фотографии из продукта
     */
    @Transactional
    public ProductDTO removePhotoUrl(String productId, String filename) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ProductNotFoundException(productId));

        if (product.getPhotos() != null) {
            product.getPhotos().removeIf(url -> url.contains(filename));
            productRepository.save(product);
        }

        return ProductDTO.fromEntity(product);
    }

    /**
     * Загрузить фотографии продукта
     */
    @Transactional
    public List<String> uploadPhotos(String productId, List<MultipartFile> photos) throws IOException {
        return fileStorageService.uploadFiles(photos, "products", productId);
    }
}