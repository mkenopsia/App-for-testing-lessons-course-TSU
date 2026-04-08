package com.example.demo.dishes;

import com.example.demo.FileStorageService;
import com.example.demo.products.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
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
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * API-тесты для DishController
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("API тесты контроллера блюд (актуальные DTO)")
class DishControllerApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DishRepository dishRepository;

    @Autowired
    private ProductRepository productRepository;

    @MockitoBean
    private FileStorageService fileStorageService;

    private String unique;
    private Dish sampleDish;
    private DishUpdateDTO validUpdateDTO;
    private String dishId;
    private Product testProduct;

    @BeforeEach
    void setUp() {
        unique = UUID.randomUUID().toString().substring(0, 8);
        
        testProduct = Product.builder()
                .name("Тестовый продукт " + unique)
                .category(ProductCategory.MEAT)
                .cooking(CookingRequirement.READY_TO_EAT)
                .calories(100.0)
                .protein(10.0)
                .fat(5.0)
                .carbs(0.0)
                .description("Тестовый продукт")
                .flags(new HashSet<>())
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        testProduct = productRepository.save(testProduct);

        Dish dish = Dish.builder()
                .name("Тестовое блюдо " + unique)
                .category(DishCategory.SALAD)
                .calories(250.0)
                .protein(10.0)
                .fat(15.0)
                .carbs(20.0)
                .portionSize(300.0)
                .flags(new HashSet<>(Set.of(ProductFlag.VEGAN)))
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        DishComposition composition = DishComposition.builder()
                .product(testProduct)
                .amount(150.0)
                .dish(dish)
                .build();
        dish.setComposition(new ArrayList<>(List.of(composition)));

        sampleDish = dishRepository.save(dish);
        dishId = sampleDish.getId();

        validUpdateDTO = DishUpdateDTO.builder()
                .name("Обновлённое блюдо " + unique)
                .category(DishCategory.SOUP)
                .calories(180.0)
                .protein(8.0)
                .fat(5.0)
                .carbs(25.0)
                .portionSize(400.0)
                .build();

        reset(fileStorageService);
    }

    @AfterEach
    void tearDown() {
        if (dishId != null) {
            dishRepository.deleteById(dishId);
        }
        if (testProduct != null) {
            productRepository.deleteById(testProduct.getId());
        }
    }

    @Nested
    @DisplayName("GET /api/dishes")
    class GetDishesTests {

        @ParameterizedTest(name = "[{index}] search={0}, category={1}, flags={2}, page={3}, size={4}")
        @CsvSource(delimiter = '|', textBlock = """
                ''     | ''       | ''       | 0 | 20
                'суп'  | 'SOUP'   | 'VEGAN'  | 0 | 10
                'блюдо'| 'SALAD'  | ''       | 0 | 100
                """)
        void shouldReturnFilteredAndPagedDishes(String search, String category, String flags,
                                                int page, int size) throws Exception {
            // Arrange
            var requestBuilder = get("/api/dishes")
                    .param("page", String.valueOf(page))
                    .param("size", String.valueOf(size));

            if (!search.isEmpty()) requestBuilder.param("search", search);
            if (!category.isEmpty()) requestBuilder.param("category", category);
            if (!flags.isEmpty()) requestBuilder.param("flags", flags);

            // Act + Assert
            mockMvc.perform(requestBuilder)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isArray());
        }

        @Test
        @DisplayName("Должен вернуть пустую страницу, если блюд нет")
        void shouldReturnEmptyPageWhenNoDishes() throws Exception {
            // Arrange
            dishRepository.deleteAll();

            // Act + Assert
            mockMvc.perform(get("/api/dishes"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", empty()));
        }
    }

    @Nested
    @DisplayName("GET /api/dishes/{id}")
    class GetDishByIdTests {

        @Test
        @DisplayName("Успешное получение блюда по существующему ID")
        void shouldReturnDishWhenIdExists() throws Exception {
            mockMvc.perform(get("/api/dishes/{id}", dishId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id", is(dishId)))
                    .andExpect(jsonPath("$.name", containsString(unique)));
        }

        @ParameterizedTest
        @ValueSource(strings = {"", " ", "invalid-id"})
        @DisplayName("Должен вернуть 404 при невалидном или несуществующем ID")
        void shouldReturnNotFoundForInvalidId(String invalidId) throws Exception {
            mockMvc.perform(get("/api/dishes/{id}", invalidId))
                    .andExpect(status().isNotFound());
        }
    }

    @Nested
    @DisplayName("POST /api/dishes")
    class CreateDishTests {

        @ParameterizedTest
        @MethodSource("validCreateDtos")
        @DisplayName("Успешное создание блюда с валидными данными")
        void shouldCreateDishWithValidData(DishCreateDTO validCreateDTO) throws Exception {
            // Arrange
            DishCreateDTO dtoWithUniqueName = validCreateDTO.toBuilder()
                    .name(validCreateDTO.name() + " " + UUID.randomUUID())
                    .build();

            dtoWithUniqueName = dtoWithUniqueName.toBuilder()
                    .composition(List.of(new DishCompositionDTO(testProduct.getId(), 200.0)))
                    .build();

            // Act + Assert
            mockMvc.perform(post("/api/dishes")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dtoWithUniqueName)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").exists())
                    .andExpect(jsonPath("$.name", containsString(validCreateDTO.name())));
        }

        static Stream<DishCreateDTO> validCreateDtos() {
            return Stream.of(
                    DishCreateDTO.builder()
                            .name("Новое блюдо")
                            .category(DishCategory.SALAD)
                            .calories(300.0)
                            .protein(12.0)
                            .fat(18.0)
                            .carbs(25.0)
                            .portionSize(350.0)
                            .composition(List.of())
                            .flags(Set.of(ProductFlag.VEGAN))
                            .build(),
                    DishCreateDTO.builder()
                            .name("Н".repeat(20))
                            .category(DishCategory.SALAD)
                            .calories(300.0)
                            .protein(12.0)
                            .fat(18.0)
                            .carbs(25.0)
                            .portionSize(350.0)
                            .composition(List.of())
                            .flags(Set.of(ProductFlag.VEGAN))
                            .build()
            );
        }

        @ParameterizedTest
        @MethodSource("invalidCreateDtos")
        @DisplayName("Должен вернуть 400 при невалидных данных")
        void shouldReturnBadRequestForInvalidData(DishCreateDTO invalidDto) throws Exception {
            // Arrange
            if (invalidDto.composition() != null && !invalidDto.composition().isEmpty()) {
                invalidDto = invalidDto.toBuilder()
                        .composition(List.of(new DishCompositionDTO(testProduct.getId(), 1.0)))
                        .build();
            }

            // Act + Assert
            mockMvc.perform(post("/api/dishes")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(invalidDto)))
                    .andExpect(status().isBadRequest());
        }

        static Stream<Arguments> invalidCreateDtos() {
            return Stream.of(
                    // name: null / пустой / слишком короткий / слишком длинный
                    Arguments.of(DishCreateDTO.builder().name(null).category(DishCategory.SALAD).calories(100.0).protein(10.0).fat(5.0).carbs(20.0).portionSize(200.0).composition(List.of(new DishCompositionDTO("prod1", 1.0))).build(), "name"),
                    Arguments.of(DishCreateDTO.builder().name("").category(DishCategory.SALAD).calories(100.0).protein(10.0).fat(5.0).carbs(20.0).portionSize(200.0).composition(List.of(new DishCompositionDTO("prod1", 1.0))).build(), "name"),
                    Arguments.of(DishCreateDTO.builder().name("A").category(DishCategory.SALAD).calories(100.0).protein(10.0).fat(5.0).carbs(20.0).portionSize(200.0).composition(List.of(new DishCompositionDTO("prod1", 1.0))).build(), "name"),
                    Arguments.of(DishCreateDTO.builder().name("A".repeat(201)).category(DishCategory.SALAD).calories(100.0).protein(10.0).fat(5.0).carbs(20.0).portionSize(200.0).composition(List.of(new DishCompositionDTO("prod1", 1.0))).build(), "name"),
                    // category: null
                    Arguments.of(DishCreateDTO.builder().name("Блюдо").category(null).calories(100.0).protein(10.0).fat(5.0).carbs(20.0).portionSize(200.0).composition(List.of(new DishCompositionDTO("prod1", 1.0))).build(), "category"),
                    // calories: null / отрицательные / < 0
                    Arguments.of(DishCreateDTO.builder().name("Блюдо").category(DishCategory.SALAD).calories(null).protein(10.0).fat(5.0).carbs(20.0).portionSize(200.0).composition(List.of(new DishCompositionDTO("prod1", 1.0))).build(), "calories"),
                    Arguments.of(DishCreateDTO.builder().name("Блюдо").category(DishCategory.SALAD).calories(-10.0).protein(10.0).fat(5.0).carbs(20.0).portionSize(200.0).composition(List.of(new DishCompositionDTO("prod1", 1.0))).build(), "calories"),
                    // protein, fat, carbs: аналогично
                    Arguments.of(DishCreateDTO.builder().name("Блюдо").category(DishCategory.SALAD).calories(100.0).protein(null).fat(5.0).carbs(20.0).portionSize(200.0).composition(List.of(new DishCompositionDTO("prod1", 1.0))).build(), "protein"),
                    Arguments.of(DishCreateDTO.builder().name("Блюдо").category(DishCategory.SALAD).calories(100.0).protein(-1.0).fat(5.0).carbs(20.0).portionSize(200.0).composition(List.of(new DishCompositionDTO("prod1", 1.0))).build(), "protein"),
                    Arguments.of(DishCreateDTO.builder().name("Блюдо").category(DishCategory.SALAD).calories(100.0).protein(10.0).fat(null).carbs(20.0).portionSize(200.0).composition(List.of(new DishCompositionDTO("prod1", 1.0))).build(), "fat"),
                    Arguments.of(DishCreateDTO.builder().name("Блюдо").category(DishCategory.SALAD).calories(100.0).protein(10.0).fat(-5.0).carbs(20.0).portionSize(200.0).composition(List.of(new DishCompositionDTO("prod1", 1.0))).build(), "fat"),
                    Arguments.of(DishCreateDTO.builder().name("Блюдо").category(DishCategory.SALAD).calories(100.0).protein(10.0).fat(5.0).carbs(null).portionSize(200.0).composition(List.of(new DishCompositionDTO("prod1", 1.0))).build(), "carbs"),
                    // portionSize: null / <0
                    Arguments.of(DishCreateDTO.builder().name("Блюдо").category(DishCategory.SALAD).calories(100.0).protein(10.0).fat(5.0).carbs(20.0).portionSize(null).composition(List.of(new DishCompositionDTO("prod1", 1.0))).build(), "portionSize"),
                    Arguments.of(DishCreateDTO.builder().name("Блюдо").category(DishCategory.SALAD).calories(100.0).protein(10.0).fat(5.0).carbs(20.0).portionSize(-1.0).composition(List.of(new DishCompositionDTO("prod1", 1.0))).build(), "portionSize"),
                    // composition: null / empty
                    Arguments.of(DishCreateDTO.builder().name("Блюдо").category(DishCategory.SALAD).calories(100.0).protein(10.0).fat(5.0).carbs(20.0).portionSize(200.0).composition(null).build(), "composition"),
                    Arguments.of(DishCreateDTO.builder().name("Блюдо").category(DishCategory.SALAD).calories(100.0).protein(10.0).fat(5.0).carbs(20.0).portionSize(200.0).composition(List.of()).build(), "composition")
            );
        }

        @Test
        @DisplayName("Должен вернуть 400 при невалидном составе (несуществующий продукт)")
        void shouldReturnBadRequestOnInvalidComposition() throws Exception {
            // Arrange
            DishCreateDTO dto = validCreateDTO().findFirst().get().toBuilder()
                    .name("Блюдо с плохим составом")
                    .composition(List.of(new DishCompositionDTO("nonexistent-product-id", 100.0)))
                    .build();

            // Act + Assert
            mockMvc.perform(post("/api/dishes")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isBadRequest());
        }

        private Stream<DishCreateDTO> validCreateDTO() {
            return Stream.of(DishCreateDTO.builder()
                    .name("Валидное блюдо")
                    .category(DishCategory.SALAD)
                    .calories(300.0)
                    .protein(12.0)
                    .fat(18.0)
                    .carbs(25.0)
                    .portionSize(350.0)
                    .composition(List.of(new DishCompositionDTO(testProduct.getId(), 200.0)))
                    .flags(Set.of(ProductFlag.VEGAN))
                    .build());
        }
    }

    @Nested
    @DisplayName("PUT /api/dishes/{id}")
    class UpdateDishTests {

        @Test
        @DisplayName("Успешное обновление существующего блюда")
        void shouldUpdateExistingDish() throws Exception {
            mockMvc.perform(put("/api/dishes/{id}", dishId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validUpdateDTO)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id", is(dishId)))
                    .andExpect(jsonPath("$.name", containsString("Обновлённое блюдо")));
        }

        @Test
        @DisplayName("Должен вернуть 404 при обновлении несуществующего блюда")
        void shouldReturnNotFoundWhenDishNotExists() throws Exception {
            mockMvc.perform(put("/api/dishes/{id}", "nonexistent-id")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validUpdateDTO)))
                    .andExpect(status().isNotFound());
        }

        @ParameterizedTest
        @MethodSource("invalidUpdateDtos")
        @DisplayName("Должен вернуть 400 при невалидных полях обновления")
        void shouldReturnBadRequestForInvalidUpdateData(DishUpdateDTO invalidDto) throws Exception {
            mockMvc.perform(put("/api/dishes/{id}", dishId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(invalidDto)))
                    .andExpect(status().isBadRequest());
        }

        static Stream<DishUpdateDTO> invalidUpdateDtos() {
            return Stream.of(
                    DishUpdateDTO.builder().name("A").build(),
                    DishUpdateDTO.builder().name("A".repeat(201)).build(),
                    DishUpdateDTO.builder().calories(-5.0).build(),
                    DishUpdateDTO.builder().protein(-1.0).build(),
                    DishUpdateDTO.builder().fat(-1.0).build(),
                    DishUpdateDTO.builder().carbs(-1.0).build(),
                    DishUpdateDTO.builder().portionSize(0.0).build()
            );
        }
    }

    @Nested
    @DisplayName("DELETE /api/dishes/{id}")
    class DeleteDishTests {

        @Test
        @DisplayName("Успешное удаление существующего блюда")
        void shouldDeleteExistingDish() throws Exception {
            mockMvc.perform(delete("/api/dishes/{id}", dishId))
                    .andExpect(status().isNoContent());

            mockMvc.perform(get("/api/dishes/{id}", dishId))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("Должен вернуть 404 при удалении несуществующего блюда")
        void shouldReturnNotFoundWhenDeletingNonExistentDish() throws Exception {
            mockMvc.perform(delete("/api/dishes/{id}", "nonexistent-id"))
                    .andExpect(status().isNotFound());
        }
    }

    @Test
    @DisplayName("GET /api/dishes/categories должен вернуть список всех категорий")
    void shouldReturnAllCategories() throws Exception {
        mockMvc.perform(get("/api/dishes/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(DishCategory.values().length)))
                .andExpect(jsonPath("$[0]", is(DishCategory.values()[0].getDisplayName())));
    }

    @Nested
    @DisplayName("POST /api/dishes/{id}/photos")
    class UploadPhotosTests {

        @Test
        @DisplayName("Успешная загрузка фотографий для существующего блюда")
        void shouldUploadPhotosSuccessfully() throws Exception {
            // Arrange
            MockMultipartFile photo1 = new MockMultipartFile("photos", "photo1.jpg",
                    MediaType.IMAGE_JPEG_VALUE, "image1".getBytes());
            MockMultipartFile photo2 = new MockMultipartFile("photos", "photo2.png",
                    MediaType.IMAGE_PNG_VALUE, "image2".getBytes());

            when(fileStorageService.uploadFiles(any(), any(), any()))
                    .thenReturn(new ArrayList<>(List.of("http://example.com/photo1.jpg", "http://example.com/photo2.png")));
            doNothing().when(fileStorageService).deleteFile(anyString(), anyString(), anyString());

            // Act + Assert
            mockMvc.perform(multipart("/api/dishes/{id}/photos", dishId)
                            .file(photo1)
                            .file(photo2))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.urls", hasSize(2)));
        }

        @Test
        @DisplayName("Должен вернуть 404 при загрузке фото для несуществующего блюда")
        void shouldReturnNotFoundWhenDishNotFound() throws Exception {
            // Arrange
            MockMultipartFile photo = new MockMultipartFile("photos", "photo.jpg",
                    MediaType.IMAGE_JPEG_VALUE, "image".getBytes());

            // Act + Assert
            mockMvc.perform(multipart("/api/dishes/{id}/photos", "nonexistent")
                            .file(photo))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("Должен вернуть ошибку при пустом списке файлов")
        void shouldReturnBadRequestWhenNoFiles() throws Exception {
            mockMvc.perform(multipart("/api/dishes/{id}/photos", dishId))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("DELETE /api/dishes/{id}/photos/{filename}")
    class DeletePhotoTests {

        @Test
        @DisplayName("Успешное удаление фотографии")
        void shouldDeletePhotoSuccessfully() throws Exception {
            String filename = "test.jpg";
            doNothing().when(fileStorageService).deleteFile("dishes", dishId, filename);

            Dish dish = dishRepository.findById(dishId).orElseThrow();
            dish.setPhotos(new ArrayList<>(List.of("http://example.com/" + filename)));
            dishRepository.save(dish);

            mockMvc.perform(delete("/api/dishes/{id}/photos/{filename}", dishId, filename))
                    .andExpect(status().isNoContent());

            verify(fileStorageService).deleteFile("dishes", dishId, filename);
        }

        @Test
        @DisplayName("Должен вернуть 404, если блюдо не найдено")
        void shouldReturnNotFoundWhenDishNotFound() throws Exception {
            mockMvc.perform(delete("/api/dishes/{id}/photos/{filename}", "nonexistent", "photo.jpg"))
                    .andExpect(status().isNotFound());
        }
    }

    @Nested
    @DisplayName("POST /api/dishes/calculate-macros")
    class CalculateMacrosTests {

        @Test
        @DisplayName("Успешный расчёт КБЖУ по валидному составу")
        void shouldCalculateMacrosSuccessfully() throws Exception {
            List<DishCompositionDTO> composition = List.of(
                    new DishCompositionDTO(testProduct.getId(), 100.0)
            );

            mockMvc.perform(post("/api/dishes/calculate-macros")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(composition)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.calories", is(100.0)))
                    .andExpect(jsonPath("$.protein", is(10.0)))
                    .andExpect(jsonPath("$.fat", is(5.0)))
                    .andExpect(jsonPath("$.carbs", is(0.0)));
        }

        @Test
        @DisplayName("Должен вернуть 400, если продукт в составе не найден")
        void shouldReturnBadRequestWhenProductNotFound() throws Exception {
            List<DishCompositionDTO> composition = List.of(
                    new DishCompositionDTO("unknown-id", 1.0)
            );

            mockMvc.perform(post("/api/dishes/calculate-macros")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(composition)))
                    .andExpect(status().isBadRequest());
        }

        @ParameterizedTest
        @MethodSource("invalidCompositions")
        @DisplayName("Должен вернуть 400 при невалидном составе (эквивалентные классы)")
        void shouldReturnBadRequestForInvalidComposition(List<DishCompositionDTO> composition) throws Exception {
            mockMvc.perform(post("/api/dishes/calculate-macros")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(composition)))
                    .andExpect(status().isBadRequest());
        }

        static Stream<List<DishCompositionDTO>> invalidCompositions() {
            return Stream.of(
                    null,
                    List.of(new DishCompositionDTO(null, 1.0)),
                    List.of(new DishCompositionDTO("", 1.0)),
                    List.of(new DishCompositionDTO("prod1", null)),
                    List.of(new DishCompositionDTO("prod1", -10.0))
            );
        }
    }

    @Nested
    @DisplayName("POST /api/dishes/check-flags")
    class CheckFlagsTests {

        @Test
        @DisplayName("Успешная проверка доступности флагов")
        void shouldCheckFlagsSuccessfully() throws Exception {
            // Arrange
            List<DishCompositionDTO> composition = List.of(
                    new DishCompositionDTO(testProduct.getId(), 100.0)
            );

            // Act +Assert
            mockMvc.perform(post("/api/dishes/check-flags")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(composition)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.vegan", is(false)));
        }

        @Test
        @DisplayName("Должен вернуть 400, если продукт не найден")
        void shouldReturnBadRequestWhenProductNotFound() throws Exception {
            // Arrange
            List<DishCompositionDTO> composition = List.of(
                    new DishCompositionDTO("unknown", 1.0)
            );

            // Act + Assert
            mockMvc.perform(post("/api/dishes/check-flags")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(composition)))
                    .andExpect(status().isBadRequest());
        }
    }
}