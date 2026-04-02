package com.example.demo.dishes;

import com.example.demo.FileStorageService;
import com.example.demo.products.Product;
import com.example.demo.products.ProductFlag;
import com.example.demo.products.ProductNotFoundException;
import com.example.demo.products.ProductRepository;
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
public class DishService {

    private final DishRepository dishRepository;
    private final ProductRepository productRepository;
    private final FileStorageService fileStorageService;

    /**
     * Получить все блюда с фильтрацией и пагинацией
     */
    public Page<DishDTO> findAll(
            String search,
            DishCategory category,
            List<ProductFlag> flags,
            Pageable pageable
    ) {
        Specification<Dish> spec = Specification.unrestricted();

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

        if (flags != null && !flags.isEmpty()) {
            spec = spec.and((root, query, cb) -> {
                Predicate[] predicates = flags.stream()
                        .map(flag -> cb.isMember(flag, root.get("flags")))
                        .toArray(Predicate[]::new);
                return cb.or(predicates);
            });
        }

        return dishRepository.findAll(spec, pageable)
                .map(DishDTO::fromEntity);
    }

    /**
     * Получить блюдо по ID
     */
    public Optional<DishDTO> findById(String id) {
        return dishRepository.findById(id)
                .map(DishDTO::fromEntity);
    }

    /**
     * Создать блюдо
     */
    @Transactional
    public DishDTO create(DishCreateDTO dto) {
        // 1. Проверяем, что все продукты существуют
        List<String> productIds = dto.composition().stream()
                .map(DishCompositionDTO::productId)
                .toList();

        List<Product> products = productRepository.findAllById(productIds);

        if (products.size() != productIds.size()) {
            throw new InvalidCompositionException("Не все продукты найдены в базе");
        }

        // 2. Создаём блюдо
        Dish dish = dto.toEntity(products);
        Dish saved = dishRepository.save(dish);

        return DishDTO.fromEntity(saved);
    }

    /**
     * Обновить блюдо
     */
    @Transactional
    public Optional<DishDTO> update(String id, DishUpdateDTO dto) {
        return dishRepository.findById(id)
                .map(dish -> {
                    // Обновляем простые поля
                    if (dto.name() != null) dish.setName(dto.name());
                    if (dto.category() != null) dish.setCategory(dto.category());
                    if (dto.calories() != null) dish.setCalories(dto.calories());
                    if (dto.protein() != null) dish.setProtein(dto.protein());
                    if (dto.fat() != null) dish.setFat(dto.fat());
                    if (dto.carbs() != null) dish.setCarbs(dto.carbs());
                    if (dto.portionSize() != null) dish.setPortionSize(dto.portionSize());
                    if (dto.flags() != null) dish.setFlags(dto.flags());

                    // Обновляем композицию
                    if (dto.composition() != null) {
                        // Очищаем старую композицию
                        dish.getComposition().clear();

                        // Загружаем новые продукты
                        List<String> productIds = dto.composition().stream()
                                .map(DishCompositionDTO::productId)
                                .toList();

                        List<Product> products = productRepository.findAllById(productIds);

                        if (products.size() != productIds.size()) {
                            throw new InvalidCompositionException("Не все продукты найдены в базе");
                        }

                        // Создаём новую композицию
                        for (int i = 0; i < dto.composition().size(); i++) {
                            DishCompositionDTO comp = dto.composition().get(i);
                            Product product = products.get(i);

                            DishComposition dishComp = DishComposition.builder()
                                    .product(product)
                                    .amount(comp.amount())
                                    .dish(dish)
                                    .build();

                            dish.addComposition(dishComp);
                        }
                    }

                    Dish updated = dishRepository.save(dish);
                    return DishDTO.fromEntity(updated);
                });
    }

    /**
     * Удалить блюдо
     */
    @Transactional
    public void delete(String id) {
        Dish dish = dishRepository.findById(id)
                .orElseThrow(() -> new DishNotFoundException(id));

         if (dish.getPhotos() != null) {
             fileStorageService.deleteAllFiles("dishes", id);
         }

        dishRepository.delete(dish);
    }

    /**
     * Проверить существует ли блюдо
     */
    public boolean existsById(String id) {
        return dishRepository.existsById(id);
    }

    /**
     * Добавить URL фотографий к блюду
     */
    @Transactional
    public DishDTO addPhotoUrls(String dishId, List<String> photoUrls) {
        Dish dish = dishRepository.findById(dishId)
                .orElseThrow(() -> new DishNotFoundException(dishId));

        if (dish.getPhotos() == null) {
            dish.setPhotos(new ArrayList<>());
        }
        dish.getPhotos().addAll(photoUrls);

        Dish updated = dishRepository.save(dish);
        return DishDTO.fromEntity(updated);
    }

    /**
     * Удалить URL фотографии из блюда
     */
    @Transactional
    public DishDTO removePhotoUrl(String dishId, String filename) {
        Dish dish = dishRepository.findById(dishId)
                .orElseThrow(() -> new DishNotFoundException(dishId));

        if (dish.getPhotos() != null) {
            dish.getPhotos().removeIf(url -> url.contains(filename));
            dishRepository.save(dish);
        }

        return DishDTO.fromEntity(dish);
    }

    /**
     * Загрузить фотографии блюда
     */
    @Transactional
    public List<String> uploadPhotos(String dishId, List<MultipartFile> photos) throws IOException {
        return fileStorageService.uploadFiles(photos, "dishes", dishId);
//        throw new UnsupportedOperationException("Требуется реализация FileStorageService");
    }

    /**
     * Автоматический расчёт КБЖУ на основе состава
     */
    public CalculatedMacros calculateMacros(List<DishCompositionDTO> composition) {
        double totalCal = 0, totalPro = 0, totalFat = 0, totalCarb = 0;

        for (DishCompositionDTO comp : composition) {
            Product product = productRepository.findById(comp.productId())
                    .orElseThrow(() -> new ProductNotFoundException(comp.productId()));

            double factor = comp.amount() / 100.0;
            totalCal += product.getCalories() * factor;
            totalPro += product.getProtein() * factor;
            totalFat += product.getFat() * factor;
            totalCarb += product.getCarbs() * factor;
        }

        return new CalculatedMacros(totalCal, totalPro, totalFat, totalCarb);
    }

    /**
     * Проверка доступности флагов на основе состава
     */
    public FlagAvailability checkFlagAvailability(List<DishCompositionDTO> composition) {
        boolean allVegan = true;
        boolean allGlutenFree = true;
        boolean allSugarFree = true;

        for (DishCompositionDTO comp : composition) {
            Product product = productRepository.findById(comp.productId())
                    .orElseThrow(() -> new ProductNotFoundException(comp.productId()));

            if (!product.getFlags().contains(ProductFlag.VEGAN)) {
                allVegan = false;
            }
            if (!product.getFlags().contains(ProductFlag.GLUTEN_FREE)) {
                allGlutenFree = false;
            }
            if (!product.getFlags().contains(ProductFlag.SUGAR_FREE)) {
                allSugarFree = false;
            }
        }

        return new FlagAvailability(allVegan, allGlutenFree, allSugarFree);
    }

    // Helper record для расчётов
    public record CalculatedMacros(Double calories, Double protein, Double fat, Double carbs) {}
    public record FlagAvailability(boolean vegan, boolean glutenFree, boolean sugarFree) {}
}