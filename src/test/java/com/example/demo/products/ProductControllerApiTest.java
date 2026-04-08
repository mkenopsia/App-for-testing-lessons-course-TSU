package com.example.demo.products;

import com.example.demo.FileStorageService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Stream;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * API-тесты для ProductController
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("API тесты контроллера продуктов")
class ProductControllerApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductRepository productRepository;

    @MockitoBean
    private FileStorageService fileStorageService;

    private String unique;
    private Product sampleProduct;
    private ProductUpdateDTO validUpdateDTO;
    private String productId;

    @BeforeEach
    void setUp() {
        unique = UUID.randomUUID().toString().substring(0, 8);

        Product product = Product.builder()
                .name("Тестовый продукт " + unique)
                .category(ProductCategory.MEAT)
                .cooking(CookingRequirement.REQUIRES_COOKING)
                .calories(110.0)
                .protein(23.0)
                .fat(2.0)
                .carbs(0.0)
                .description("Охлаждённое филе без кожи")
                .flags(new HashSet<>(Set.of(ProductFlag.GLUTEN_FREE)))
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        sampleProduct = productRepository.save(product);
        productId = sampleProduct.getId();

        validUpdateDTO = ProductUpdateDTO.builder()
                .name("Обновлённый продукт " + unique)
                .category(ProductCategory.FROZEN)
                .cooking(CookingRequirement.SEMI_FINISHED)
                .calories(90.0)
                .protein(5.0)
                .fat(3.0)
                .carbs(12.0)
                .description("Замороженный полуфабрикат")
                .flags(new HashSet<>(Set.of(ProductFlag.GLUTEN_FREE)))
                .build();

        reset(fileStorageService);
    }

    @AfterEach
    void tearDown() {
        if (productId != null) {
            productRepository.deleteById(productId);
        }
    }

    @Nested
    @DisplayName("GET /api/products")
    class GetProductsTests {

        @ParameterizedTest(name = "[{index}] search={0}, category={1}, cooking={2}, flags={3}, sort={4}, page={5}, size={6}")
        @CsvSource(delimiter = '|', textBlock = """
                ''     | ''        | ''                | ''            | name  | 0 | 20
                'филе' | 'MEAT'    | 'REQUIRES_COOKING'| 'GLUTEN_FREE' | -name | 0 | 10
                ''     | 'VEGETABLES'| ''              | 'VEGAN'       | calories| 0 | 100
                """)
        void shouldReturnFilteredAndPagedProducts(String search, String category, String cooking, String flags,
                                                  String sort, int page, int size) throws Exception {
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
                    .andExpect(jsonPath("$.content").isArray());
        }

        @Test
        @DisplayName("Должен вернуть пустую страницу, если продуктов нет")
        void shouldReturnEmptyPageWhenNoProducts() throws Exception {
            productRepository.deleteAll();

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
            mockMvc.perform(get("/api/products/{id}", productId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id", is(productId)))
                    .andExpect(jsonPath("$.name", containsString(unique)));
        }

        @ParameterizedTest
        @ValueSource(strings = {"", " ", "invalid-id"})
        @DisplayName("Должен вернуть 404 при невалидном или несуществующем ID")
        void shouldReturnNotFoundForInvalidId(String invalidId) throws Exception {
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
            // Arrange
            ProductCreateDTO dtoWithUniqueName = validCreateDTO.toBuilder()
                    .name(validCreateDTO.name() + " " + UUID.randomUUID())
                    .build();

            // Act
            mockMvc.perform(post("/api/products")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dtoWithUniqueName)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").exists())
                    .andExpect(jsonPath("$.name", containsString(validCreateDTO.name())));

            // Assert
            productRepository.existsByName(dtoWithUniqueName.name());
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
                            .name("Н".repeat(20))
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
            mockMvc.perform(put("/api/products/{id}", productId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validUpdateDTO)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id", is(productId)))
                    .andExpect(jsonPath("$.name", containsString("Обновлённый продукт")));
        }

        @Test
        @DisplayName("Должен вернуть 404 при обновлении несуществующего продукта")
        void shouldReturnNotFoundWhenProductNotExists() throws Exception {
            mockMvc.perform(put("/api/products/{id}", "nonexistent-id-12345")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validUpdateDTO)))
                    .andExpect(status().isNotFound());
        }

        @ParameterizedTest
        @MethodSource("invalidUpdateDtos")
        @DisplayName("Должен вернуть 400 при невалидных полях обновления")
        void shouldReturnBadRequestForInvalidUpdateData(ProductUpdateDTO invalidDto) throws Exception {
            mockMvc.perform(put("/api/products/{id}", productId)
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
            // Act
            mockMvc.perform(delete("/api/products/{id}", productId))
                    .andExpect(status().isNoContent());

            // Assert
            mockMvc.perform(get("/api/products/{id}", productId))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("Должен вернуть 404 при удалении несуществующего продукта")
        void shouldReturnNotFoundWhenDeletingNonExistentProduct() throws Exception {
            mockMvc.perform(delete("/api/products/{id}", "nonexistent-id"))
                    .andExpect(status().isNotFound());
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
            mockMvc.perform(get("/api/products/{id}/used-in", productId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", empty()));
        }

        @Test
        @DisplayName("Должен вернуть пустой список, если продукт не используется")
        void shouldReturnEmptyListWhenNotUsed() throws Exception {
            mockMvc.perform(get("/api/products/{id}/used-in", productId))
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

            when(fileStorageService.uploadFiles(any(), any(), any()))
                    .thenReturn(new ArrayList<>(List.of("http://example.com/photo1.jpg", "http://example.com/photo2.png")));
            doNothing().when(fileStorageService).deleteFile(anyString(), anyString(), anyString());

            mockMvc.perform(multipart("/api/products/{id}/photos", productId)
                            .file(photo1)
                            .file(photo2))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.urls", hasSize(2)));
        }

        @Test
        @DisplayName("Должен вернуть 404 при загрузке фото для несуществующего продукта")
        void shouldReturnNotFoundWhenProductNotFound() throws Exception {
            // Arrange
            MockMultipartFile photo = new MockMultipartFile("photos", "photo.jpg",
                    MediaType.IMAGE_JPEG_VALUE, "image".getBytes());

            // Act+ Assert
            mockMvc.perform(multipart("/api/products/{id}/photos", "nonexistent")
                            .file(photo))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("Должен вернуть ошибку при пустом списке файлов")
        void shouldReturnBadRequestWhenNoFiles() throws Exception {
            mockMvc.perform(multipart("/api/products/{id}/photos", productId))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("DELETE /api/products/{id}/photos/{filename}")
    class DeletePhotoTests {

        @Test
        @DisplayName("Успешное удаление фотографии")
        void shouldDeletePhotoSuccessfully() throws Exception {
            // Arrange
            String filename = "test.jpg";
            doNothing().when(fileStorageService).deleteFile("products", productId, filename);

            Product product = productRepository.findById(productId).orElseThrow();
            product.setPhotos(new ArrayList<>(List.of("http://example.com/" + filename)));
            productRepository.save(product);

            // Act
            mockMvc.perform(delete("/api/products/{id}/photos/{filename}", productId, filename))
                    .andExpect(status().isNoContent());

            // Assert
            verify(fileStorageService).deleteFile("products", productId, filename);
        }

        @Test
        @DisplayName("Должен вернуть 404, если продукт не найден")
        void shouldReturnNotFoundWhenProductNotFound() throws Exception {
            mockMvc.perform(delete("/api/products/{id}/photos/{filename}", "nonexistent", "photo.jpg"))
                    .andExpect(status().isNotFound());
        }
    }
}