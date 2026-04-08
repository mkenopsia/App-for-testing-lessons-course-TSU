package com.example.demo.dishes;

import com.example.demo.FileStorageService;
import com.example.demo.products.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/dishes")
@RequiredArgsConstructor
public class DishController {

    private final DishService dishService;
    private final FileStorageService fileStorageService;

    /**
     * GET /api/dishes
     * Получить список блюд с фильтрацией и пагинацией
     */
    @GetMapping
    public ResponseEntity<Page<DishDTO>> getDishes(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) List<String> flags,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        PageRequest pageable = PageRequest.of(page, size);

        DishCategory dishCategory = DishCategory.fromValue(category);
        List<ProductFlag> productFlags = flags != null ?
                flags.stream().map(ProductFlag::fromValue).toList()
                : List.of();

        Page<DishDTO> dishes = dishService.findAll(
                search, dishCategory, productFlags, pageable
        );

        return ResponseEntity.ok(dishes);
    }

    /**
     * GET /api/dishes/{id}
     * Получить блюдо по ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<DishDTO> getDish(@PathVariable String id) {
        return dishService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * POST /api/dishes
     * Создать новое блюдо
     */
    @PostMapping
    public ResponseEntity<DishDTO> createDish(@RequestBody @Valid DishCreateDTO dto) {
        try {
            DishDTO created = dishService.create(dto);
            return ResponseEntity.status(HttpStatus.CREATED).body(created);
        } catch (InvalidCompositionException e) {
            return ResponseEntity.badRequest().body(null);
        }
    }

    /**
     * PUT /api/dishes/{id}
     * Обновить блюдо
     */
    @PutMapping("/{id}")
    public ResponseEntity<DishDTO> updateDish(
            @PathVariable String id,
            @RequestBody @Valid DishUpdateDTO dto
    ) {
        try {
            return dishService.update(id, dto)
                    .map(ResponseEntity::ok)
                    .orElse(ResponseEntity.notFound().build());
        } catch (InvalidCompositionException e) {
            return ResponseEntity.badRequest().body(null);
        }
    }

    /**
     * DELETE /api/dishes/{id}
     * Удалить блюдо
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDish(@PathVariable String id) {
        try {
            dishService.delete(id);
            return ResponseEntity.noContent().build();
        } catch (DishNotFoundException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * GET /api/dishes/categories
     * Получить список категорий
     */
    @GetMapping("/categories")
    public ResponseEntity<List<String>> getCategories() {
        List<String> categories = Arrays.stream(DishCategory.values())
                .map(DishCategory::getDisplayName)
                .toList();
        return ResponseEntity.ok(categories);
    }

    /**
     * POST /api/dishes/{id}/photos
     * Загрузить фотографии блюда
     */
    @PostMapping(value = "/{id}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> uploadDishPhotos(
            @PathVariable String id,
            @RequestPart("photos") List<MultipartFile> photos
    ) {
        try {
             List<String> urls = dishService.uploadPhotos(id, photos);
             dishService.addPhotoUrls(id, urls);
             return ResponseEntity.ok(Map.of("urls", urls));
        } catch (DishNotFoundException e) {
            return ResponseEntity.notFound().build();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * DELETE /api/dishes/{id}/photos/{filename}
     * Удалить фотографию блюда
     */
    @DeleteMapping("/{id}/photos/{filename}")
    public ResponseEntity<Void> deleteDishPhoto(
            @PathVariable String id,
            @PathVariable String filename
    ) {
        try {
             dishService.removePhotoUrl(id, filename);
             fileStorageService.deleteFile("dishes", id, filename);

            return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
        } catch (DishNotFoundException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * POST /api/dishes/calculate-macros
     * Рассчитать КБЖУ на основе состава (для фронтенда)
     */
    @PostMapping("/calculate-macros")
    public ResponseEntity<DishService.CalculatedMacros> calculateMacros(
            @RequestBody @Valid List<DishCompositionDTO> composition
    ) {
        try {
            DishService.CalculatedMacros macros = dishService.calculateMacros(composition);
            return ResponseEntity.ok(macros);
        } catch (ProductNotFoundException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * POST /api/dishes/check-flags
     * Проверить доступность флагов на основе состава
     */
    @PostMapping("/check-flags")
    public ResponseEntity<DishService.FlagAvailability> checkFlags(
            @RequestBody List<DishCompositionDTO> composition
    ) {
        try {
            DishService.FlagAvailability availability = dishService.checkFlagAvailability(composition);
            return ResponseEntity.ok(availability);
        } catch (ProductNotFoundException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String handle(BindException e) {
        return e.getMessage();
    }
}