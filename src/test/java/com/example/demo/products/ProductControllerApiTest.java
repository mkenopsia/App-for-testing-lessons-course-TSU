package com.example.demo.products;

import com.example.demo.DishSummaryDTO;
import com.example.demo.FileStorageService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentMatchers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * API-тесты для ProductController
 */
@WebMvcTest(ProductController.class)
@DisplayName("API тесты контроллера продуктов")
class ProductControllerApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ProductService productService;

    @MockitoBean
    private FileStorageService fileStorageService;

    private ProductDTO sampleProduct;
    private ProductUpdateDTO validUpdateDTO;
    private final String PRODUCT_ID = "507f1f77bcf86cd799439011";

    @BeforeEach
    void setUp() {
        sampleProduct = ProductDTO.builder()
                .id(PRODUCT_ID)
                .name("Куриное филе")
                .photos(List.of("http://example.com/photo.jpg"))
                .category(ProductCategory.MEAT.getDisplayName())
                .cooking(CookingRequirement.REQUIRES_COOKING.getDisplayName())
                .calories(110.0)
                .protein(23.0)
                .fat(2.0)
                .carbs(0.0)
                .description("Охлаждённое филе без кожи")
                .flags(Set.of(ProductFlag.GLUTEN_FREE.getDisplayName()))
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        validUpdateDTO = ProductUpdateDTO.builder()
                .name("Обновлённый продукт")
                .category(ProductCategory.FROZEN)
                .cooking(CookingRequirement.SEMI_FINISHED)
                .calories(90.0)
                .protein(5.0)
                .fat(3.0)
                .carbs(12.0)
                .description("Замороженный полуфабрикат")
                .flags(Set.of(ProductFlag.GLUTEN_FREE))
                .build();

        reset(productService, fileStorageService);
    }

    @Nested
    @DisplayName("GET /api/products")
    class GetProductsTests {

        @ParameterizedTest(name = "[{index}] search={0}, category={1}, cooking={2}, flags={3}, sort={4}, page={5}, size={6}")
        @CsvSource(delimiter = '|', textBlock = """
                ''     | ''        | ''                | ''            | name  | 0 | 20
                'филе' | 'MEAT'    | 'REQUIRES_COOKING'| 'GLUTEN_FREE' | -name | 0 | 10
                ''     | 'VEGETABLES'| ''              | 'VEGAN'       | calories| 0 | 100
                ''     | ''        | ''                | ''            | invalid| 0 | 20
                """)
        void shouldReturnFilteredAndPagedProducts(String search, String category, String cooking, String flags,
                                                  String sort, int page, int size) throws Exception {
            // Arrange
            Sort.Direction direction = sort.startsWith("-") ? Sort.Direction.DESC : Sort.Direction.ASC;
            String sortBy = sort.replace("-", "");
            PageRequest pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));

            PageImpl<ProductDTO> pageResponse = new PageImpl<>(List.of(sampleProduct), pageable, 1);
            when(productService.findAll(any(), any(), any(), any(), any()))
                    .thenReturn(pageResponse);

            // Act + Assert
            var requestBuilder = get("/api/products")
                    .param("page", String.valueOf(page))
                    .param("size", String.valueOf(size))
                    .param("sort", sort);

            if (!search.isEmpty()) requestBuilder.param("search", search);
            if (!category.isEmpty()) requestBuilder.param("category", category);
            if (!cooking.isEmpty()) requestBuilder.param("cooking", cooking);
            if (!flags.isEmpty()) requestBuilder.param("flags", flags);

            mockMvc.perform(requestBuilder)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[0].id", is(PRODUCT_ID)))
                    .andExpect(jsonPath("$.totalElements", is(1)));
        }

        @Test
        @DisplayName("Должен вернуть пустую страницу, если продуктов нет")
        void shouldReturnEmptyPageWhenNoProducts() throws Exception {
            when(productService.findAll(any(), any(), any(), any(), any()))
                    .thenReturn(Page.empty());

            mockMvc.perform(get("/api/products"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", empty()));
        }
    }

    @Nested
    @DisplayName("GET /api/products/{id}")
    class GetProductByIdTests {

        @Test
        @DisplayName("Успешное получение продукта по существующему ID")
        void shouldReturnProductWhenIdExists() throws Exception {
            when(productService.findById(PRODUCT_ID)).thenReturn(Optional.of(sampleProduct));

            mockMvc.perform(get("/api/products/{id}", PRODUCT_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id", is(PRODUCT_ID)))
                    .andExpect(jsonPath("$.name", is(sampleProduct.name())));
        }

        @ParameterizedTest
        @ValueSource(strings = {"", " ", "invalid-id"})
        @DisplayName("Должен вернуть 404 при невалидном или несуществующем ID")
        void shouldReturnNotFoundForInvalidId(String invalidId) throws Exception {
            when(productService.findById(invalidId)).thenReturn(Optional.empty());

            mockMvc.perform(get("/api/products/{id}", invalidId))
                    .andExpect(status().isNotFound());
        }
    }

    @Nested
    @DisplayName("POST /api/products")
    class CreateProductTests {

        @ParameterizedTest
        @MethodSource("validCreateDtos")
        @DisplayName("Успешное создание продукта с валидными данными")
        void shouldCreateProductWithValidData(ProductCreateDTO validCreateDTO) throws Exception {
            when(productService.create(ArgumentMatchers.any(ProductCreateDTO.class))).thenReturn(sampleProduct);

            mockMvc.perform(post("/api/products")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validCreateDTO)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id", is(PRODUCT_ID)));
        }

        static Stream<ProductCreateDTO> validCreateDtos() {
            return Stream.of(
                    ProductCreateDTO.builder()
                            .name("Новый продукт")
                            .category(ProductCategory.VEGETABLES)
                            .cooking(CookingRequirement.READY_TO_EAT)
                            .calories(50.0)
                            .protein(1.0)
                            .fat(0.5)
                            .carbs(10.0)
                            .description("Свежие овощи")
                            .flags(Set.of(ProductFlag.VEGAN))
                            .build(),
                    ProductCreateDTO.builder()
                            .name("Н".repeat(200))
                            .category(ProductCategory.VEGETABLES)
                            .cooking(CookingRequirement.READY_TO_EAT)
                            .calories(50.0)
                            .protein(1.0)
                            .fat(0.5)
                            .carbs(10.0)
                            .description("Свежие овощи")
                            .flags(Set.of(ProductFlag.VEGAN))
                            .build()
            );
        }

        @ParameterizedTest
        @MethodSource("invalidCreateDtos")
        @DisplayName("Должен вернуть 400 при невалидных данных")
        void shouldReturnBadRequestForInvalidData(ProductCreateDTO invalidDto) throws Exception {
            mockMvc.perform(post("/api/products")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(invalidDto)))
                    .andExpect(status().isBadRequest());
        }

        static Stream<ProductCreateDTO> invalidCreateDtos() {
            return Stream.of(
                    // name: null / пустой / короткий / длинный
                    ProductCreateDTO.builder().name(null).category(ProductCategory.MEAT).cooking(CookingRequirement.READY_TO_EAT).calories(100.0).protein(10.0).fat(5.0).carbs(20.0).description("desc").flags(Set.of()).build(),
                    ProductCreateDTO.builder().name("").category(ProductCategory.MEAT).cooking(CookingRequirement.READY_TO_EAT).calories(100.0).protein(10.0).fat(5.0).carbs(20.0).description("desc").flags(Set.of()).build(),
                    ProductCreateDTO.builder().name("A").category(ProductCategory.MEAT).cooking(CookingRequirement.READY_TO_EAT).calories(100.0).protein(10.0).fat(5.0).carbs(20.0).description("desc").flags(Set.of()).build(),
                    ProductCreateDTO.builder().name("A".repeat(201)).category(ProductCategory.MEAT).cooking(CookingRequirement.READY_TO_EAT).calories(100.0).protein(10.0).fat(5.0).carbs(20.0).description("desc").flags(Set.of()).build(),
                    // category: null
                    ProductCreateDTO.builder().name("Продукт").category(null).cooking(CookingRequirement.READY_TO_EAT).calories(100.0).protein(10.0).fat(5.0).carbs(20.0).description("desc").flags(Set.of()).build(),
                    // cooking: null
                    ProductCreateDTO.builder().name("Продукт").category(ProductCategory.MEAT).cooking(null).calories(100.0).protein(10.0).fat(5.0).carbs(20.0).description("desc").flags(Set.of()).build(),
                    // calories: null / отрицательные
                    ProductCreateDTO.builder().name("Продукт").category(ProductCategory.MEAT).cooking(CookingRequirement.READY_TO_EAT).calories(null).protein(10.0).fat(5.0).carbs(20.0).description("desc").flags(Set.of()).build(),
                    ProductCreateDTO.builder().name("Продукт").category(ProductCategory.MEAT).cooking(CookingRequirement.READY_TO_EAT).calories(-10.0).protein(10.0).fat(5.0).carbs(20.0).description("desc").flags(Set.of()).build(),
                    // protein: null / <0 / >100
                    ProductCreateDTO.builder().name("Продукт").category(ProductCategory.MEAT).cooking(CookingRequirement.READY_TO_EAT).calories(100.0).protein(null).fat(5.0).carbs(20.0).description("desc").flags(Set.of()).build(),
                    ProductCreateDTO.builder().name("Продукт").category(ProductCategory.MEAT).cooking(CookingRequirement.READY_TO_EAT).calories(100.0).protein(-1.0).fat(5.0).carbs(20.0).description("desc").flags(Set.of()).build(),
                    ProductCreateDTO.builder().name("Продукт").category(ProductCategory.MEAT).cooking(CookingRequirement.READY_TO_EAT).calories(100.0).protein(101.0).fat(5.0).carbs(20.0).description("desc").flags(Set.of()).build(),
                    // fat: null / <0 / >100
                    ProductCreateDTO.builder().name("Продукт").category(ProductCategory.MEAT).cooking(CookingRequirement.READY_TO_EAT).calories(100.0).protein(10.0).fat(null).carbs(20.0).description("desc").flags(Set.of()).build(),
                    ProductCreateDTO.builder().name("Продукт").category(ProductCategory.MEAT).cooking(CookingRequirement.READY_TO_EAT).calories(100.0).protein(10.0).fat(-1.0).carbs(20.0).description("desc").flags(Set.of()).build(),
                    ProductCreateDTO.builder().name("Продукт").category(ProductCategory.MEAT).cooking(CookingRequirement.READY_TO_EAT).calories(100.0).protein(10.0).fat(101.0).carbs(20.0).description("desc").flags(Set.of()).build(),
                    // carbs: null / <0 / >100
                    ProductCreateDTO.builder().name("Продукт").category(ProductCategory.MEAT).cooking(CookingRequirement.READY_TO_EAT).calories(100.0).protein(10.0).fat(5.0).carbs(null).description("desc").flags(Set.of()).build(),
                    ProductCreateDTO.builder().name("Продукт").category(ProductCategory.MEAT).cooking(CookingRequirement.READY_TO_EAT).calories(100.0).protein(10.0).fat(5.0).carbs(-1.0).description("desc").flags(Set.of()).build(),
                    ProductCreateDTO.builder().name("Продукт").category(ProductCategory.MEAT).cooking(CookingRequirement.READY_TO_EAT).calories(100.0).protein(10.0).fat(5.0).carbs(101.0).description("desc").flags(Set.of()).build(),
                    // description: >1000
                    ProductCreateDTO.builder().name("Продукт").category(ProductCategory.MEAT).cooking(CookingRequirement.READY_TO_EAT).calories(100.0).protein(10.0).fat(5.0).carbs(20.0).description("A".repeat(1001)).flags(Set.of()).build()
            );
        }
    }

    @Nested
    @DisplayName("PUT /api/products/{id}")
    class UpdateProductTests {

        @Test
        @DisplayName("Успешное обновление существующего продукта")
        void shouldUpdateExistingProduct() throws Exception {
            when(productService.update(eq(PRODUCT_ID), ArgumentMatchers.any(ProductUpdateDTO.class)))
                    .thenReturn(Optional.of(sampleProduct));

            mockMvc.perform(put("/api/products/{id}", PRODUCT_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validUpdateDTO)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id", is(PRODUCT_ID)));
        }

        @Test
        @DisplayName("Должен вернуть 404 при обновлении несуществующего продукта")
        void shouldReturnNotFoundWhenProductNotExists() throws Exception {
            when(productService.update(eq("nonexistent"), ArgumentMatchers.any(ProductUpdateDTO.class)))
                    .thenReturn(Optional.empty());

            mockMvc.perform(put("/api/products/{id}", "nonexistent")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validUpdateDTO)))
                    .andExpect(status().isNotFound());
        }

        @ParameterizedTest
        @MethodSource("invalidUpdateDtos")
        @DisplayName("Должен вернуть 400 при невалидных полях обновления")
        void shouldReturnBadRequestForInvalidUpdateData(ProductUpdateDTO invalidDto) throws Exception {
            mockMvc.perform(put("/api/products/{id}", PRODUCT_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(invalidDto)))
                    .andExpect(status().isBadRequest());
        }

        static Stream<ProductUpdateDTO> invalidUpdateDtos() {
            return Stream.of(
                    ProductUpdateDTO.builder().name("A").build(),
                    ProductUpdateDTO.builder().name("A".repeat(201)).build(),
                    ProductUpdateDTO.builder().name("Название").calories(-1.0).build(),
                    ProductUpdateDTO.builder().name("Название").protein(101.0).build(),
                    ProductUpdateDTO.builder().name("Название").fat(-1.0).build(),
                    ProductUpdateDTO.builder().name("Название").carbs(-1.0).build(),
                    ProductUpdateDTO.builder().name("Название").description("A".repeat(1001)).build()
            );
        }
    }

    @Nested
    @DisplayName("DELETE /api/products/{id}")
    class DeleteProductTests {

        @Test
        @DisplayName("Успешное удаление существующего продукта")
        void shouldDeleteExistingProduct() throws Exception {
            doNothing().when(productService).delete(PRODUCT_ID);

            mockMvc.perform(delete("/api/products/{id}", PRODUCT_ID))
                    .andExpect(status().isNoContent());

            verify(productService, times(1)).delete(PRODUCT_ID);
        }

        @Test
        @DisplayName("Должен вернуть 404 при удалении несуществующего продукта")
        void shouldReturnNotFoundWhenDeletingNonExistentProduct() throws Exception {
            doThrow(new ProductNotFoundException("Not found")).when(productService).delete("nonexistent");

            mockMvc.perform(delete("/api/products/{id}", "nonexistent"))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("Должен вернуть 409 Conflict, если продукт используется в блюдах")
        void shouldReturnConflictWhenProductInUse() throws Exception {
            doThrow(new ProductInUseException("Product is used in dishes", List.of())).when(productService).delete(PRODUCT_ID);

            mockMvc.perform(delete("/api/products/{id}", PRODUCT_ID))
                    .andExpect(status().isConflict());
        }
    }

    @Test
    @DisplayName("GET /api/products/categories должен вернуть список всех категорий")
    void shouldReturnAllCategories() throws Exception {
        mockMvc.perform(get("/api/products/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(ProductCategory.values().length)))
                .andExpect(jsonPath("$[0]", is(ProductCategory.values()[0].getDisplayName())));
    }

    @Nested
    @DisplayName("GET /api/products/{id}/used-in")
    class GetProductUsageTests {

        @Test
        @DisplayName("Успешное получение списка блюд, где используется продукт")
        void shouldReturnDishesWhereProductUsed() throws Exception {
            List<DishSummaryDTO> dishes = List.of(
                    new DishSummaryDTO("dish1", "Салат")
            );
            when(productService.findUsedInDishes(PRODUCT_ID)).thenReturn(dishes);

            mockMvc.perform(get("/api/products/{id}/used-in", PRODUCT_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].id", is("dish1")));
        }

        @Test
        @DisplayName("Должен вернуть пустой список, если продукт не используется")
        void shouldReturnEmptyListWhenNotUsed() throws Exception {
            when(productService.findUsedInDishes(PRODUCT_ID)).thenReturn(List.of());

            mockMvc.perform(get("/api/products/{id}/used-in", PRODUCT_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", empty()));
        }
    }

    @Nested
    @DisplayName("POST /api/products/{id}/photos")
    class UploadPhotosTests {

        @Test
        @DisplayName("Успешная загрузка фотографий для существующего продукта")
        void shouldUploadPhotosSuccessfully() throws Exception {
            MockMultipartFile photo1 = new MockMultipartFile("photos", "photo1.jpg",
                    MediaType.IMAGE_JPEG_VALUE, "image1".getBytes());
            MockMultipartFile photo2 = new MockMultipartFile("photos", "photo2.png",
                    MediaType.IMAGE_PNG_VALUE, "image2".getBytes());

            List<String> expectedUrls = List.of("http://example.com/photo1.jpg", "http://example.com/photo2.png");
            when(productService.uploadPhotos(eq(PRODUCT_ID), anyList())).thenReturn(expectedUrls);
            doNothing().when(productService).addPhotoUrls(eq(PRODUCT_ID), eq(expectedUrls));

            mockMvc.perform(multipart("/api/products/{id}/photos", PRODUCT_ID)
                            .file(photo1)
                            .file(photo2))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.urls", hasSize(2)))
                    .andExpect(jsonPath("$.urls[0]", is(expectedUrls.get(0))));
        }

        @Test
        @DisplayName("Должен вернуть 404 при загрузке фото для несуществующего продукта")
        void shouldReturnNotFoundWhenProductNotFound() throws Exception {
            MockMultipartFile photo = new MockMultipartFile("photos", "photo.jpg",
                    MediaType.IMAGE_JPEG_VALUE, "image".getBytes());
            when(productService.uploadPhotos(eq("nonexistent"), anyList()))
                    .thenThrow(new ProductNotFoundException("Not found"));

            mockMvc.perform(multipart("/api/products/{id}/photos", "nonexistent")
                            .file(photo))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("Должен вернуть ошибку при пустом списке файлов")
        void shouldReturnBadRequestWhenNoFiles() throws Exception {
            mockMvc.perform(multipart("/api/products/{id}/photos", PRODUCT_ID))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("DELETE /api/products/{id}/photos/{filename}")
    class DeletePhotoTests {

        @Test
        @DisplayName("Успешное удаление фотографии")
        void shouldDeletePhotoSuccessfully() throws Exception {
            String filename = "photo.jpg";
            doNothing().when(productService).removePhotoUrl(PRODUCT_ID, filename);
            doNothing().when(fileStorageService).deleteFile("products", PRODUCT_ID, filename);

            mockMvc.perform(delete("/api/products/{id}/photos/{filename}", PRODUCT_ID, filename))
                    .andExpect(status().isNoContent());

            verify(productService).removePhotoUrl(PRODUCT_ID, filename);
            verify(fileStorageService).deleteFile("products", PRODUCT_ID, filename);
        }

        @Test
        @DisplayName("Должен вернуть 404, если продукт не найден")
        void shouldReturnNotFoundWhenProductNotFound() throws Exception {
            doThrow(new ProductNotFoundException("Not found")).when(productService).removePhotoUrl(anyString(), anyString());

            mockMvc.perform(delete("/api/products/{id}/photos/{filename}", "nonexistent", "photo.jpg"))
                    .andExpect(status().isNotFound());
        }
    }
}