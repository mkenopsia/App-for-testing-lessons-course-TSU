package com.example.demo.dishes;

import com.example.demo.FileStorageService;
import com.example.demo.products.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * API-тесты для DishController
 */
@WebMvcTest(DishController.class)
@DisplayName("API тесты контроллера блюд (актуальные DTO)")
class DishControllerApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private DishService dishService;

    @MockitoBean
    private FileStorageService fileStorageService;

    private DishDTO sampleDish;
    private DishCreateDTO validCreateDTO;
    private DishUpdateDTO validUpdateDTO;
    private final String DISH_ID = "507f1f77bcf86cd799439011";

    @BeforeEach
    void setUp() {
        // инициализация общих тестовых объектов
        sampleDish = DishDTO.builder()
                .id(DISH_ID)
                .name("Салат Цезарь")
                .category(DishCategory.SALAD.getDisplayName())
                .calories(250.0)
                .protein(10.0)
                .fat(15.0)
                .carbs(20.0)
                .portionSize(300.0)
                .composition(List.of(new DishCompositionDTO("prod1", 150.0)))
                .flags(Set.of(ProductFlag.VEGAN.getDisplayName()))
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        validCreateDTO = DishCreateDTO.builder()
                .name("Новое блюдо")
                .category(DishCategory.SALAD)
                .calories(300.0)
                .protein(12.0)
                .fat(18.0)
                .carbs(25.0)
                .portionSize(350.0)
                .composition(List.of(new DishCompositionDTO("prod1", 200.0)))
                .flags(Set.of(ProductFlag.VEGAN))
                .build();

        validUpdateDTO = DishUpdateDTO.builder()
                .name("Обновлённое блюдо")
                .category(DishCategory.SOUP)
                .calories(180.0)
                .protein(8.0)
                .fat(5.0)
                .carbs(25.0)
                .portionSize(400.0)
                .build();

        reset(dishService, fileStorageService);
    }

    @Nested
    @DisplayName("GET /api/dishes")
    class GetDishesTests {

        @ParameterizedTest(name = "[{index}] search={0}, category={1}, flags={2}, page={3}, size={4}")
        @CsvSource(delimiter = '|', textBlock = """
                ''     | ''       | ''       | 0  | 20
                'суп'  | 'SOUP'   | 'VEGAN'  | 0  | 10
                'блюдо'| 'SALAD'  | ''       | 0  | 100
                """)
        void shouldReturnFilteredAndPagedDishes(String search, String category, String flags,
                                                int page, int size) throws Exception {
            // Arrange
            PageRequest pageable = PageRequest.of(page, size);

            PageImpl<DishDTO> pageResponse = new PageImpl<>(List.of(sampleDish), pageable, 1);
            when(dishService.findAll(any(),  any(),  any(), any()))
                    .thenReturn(pageResponse);

            // Act + Assert
            var requestBuilder = get("/api/dishes")
                    .param("page", String.valueOf(page))
                    .param("size", String.valueOf(size));

            if (!search.isEmpty()) requestBuilder.param("search", search);
            if (!category.isEmpty()) requestBuilder.param("category", category);
            if (!flags.isEmpty()) requestBuilder.param("flags", flags);

            mockMvc.perform(requestBuilder)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[0].id", is(DISH_ID)))
                    .andExpect(jsonPath("$.totalElements", is(1)));
        }

        @Test
        @DisplayName("Должен вернуть пустой список, если блюд нет")
        void shouldReturnEmptyPageWhenNoDishes() throws Exception {
            when(dishService.findAll(any(), any(), any(), any()))
                    .thenReturn(Page.empty());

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
            when(dishService.findById(DISH_ID)).thenReturn(Optional.of(sampleDish));

            mockMvc.perform(get("/api/dishes/{id}", DISH_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id", is(DISH_ID)))
                    .andExpect(jsonPath("$.name", is(sampleDish.name())))
                    .andExpect(jsonPath("$.calories", is(sampleDish.calories())));
        }

        @ParameterizedTest
        @ValueSource(strings = {"", " ", "invalid-id-format"})
        @DisplayName("Должен вернуть 404 при невалидном или несуществующем ID")
        void shouldReturnNotFoundForInvalidId(String invalidId) throws Exception {
            when(dishService.findById(invalidId)).thenReturn(Optional.empty());

            mockMvc.perform(get("/api/dishes/{id}", invalidId))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("Граничный случай: ID нулевой длины")
        void shouldHandleEmptyId() throws Exception {
            mockMvc.perform(get("/api/dishes/ "))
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
            when(dishService.create(any(DishCreateDTO.class))).thenReturn(sampleDish);

            mockMvc.perform(post("/api/dishes")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validCreateDTO)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id", is(DISH_ID)))
                    .andExpect(jsonPath("$.calories", is(sampleDish.calories())));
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
                            .composition(List.of(new DishCompositionDTO("prod1", 200.0)))
                            .flags(Set.of(ProductFlag.VEGAN))
                            .build(),
                    DishCreateDTO.builder()
                            .name("Н".repeat(200))
                            .category(DishCategory.SALAD)
                            .calories(300.0)
                            .protein(12.0)
                            .fat(18.0)
                            .carbs(25.0)
                            .portionSize(350.0)
                            .composition(List.of(new DishCompositionDTO("prod1", 200.0)))
                            .flags(Set.of(ProductFlag.VEGAN))
                            .build()
            );
        }

        @ParameterizedTest
        @MethodSource("invalidCreateDtos")
        @DisplayName("Должен вернуть 400 Bad Request при невалидных данных")
        void shouldReturnBadRequestForInvalidData(DishCreateDTO invalidDto, String expectedErrorField) throws Exception {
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
        @DisplayName("Должен вернуть 400 при исключении InvalidCompositionException от сервиса")
        void shouldReturnBadRequestOnInvalidComposition() throws Exception {
            when(dishService.create(any(DishCreateDTO.class)))
                    .thenThrow(new InvalidCompositionException("Invalid composition"));

            mockMvc.perform(post("/api/dishes")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validCreateDTO)))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("PUT /api/dishes/{id}")
    class UpdateDishTests {

        @Test
        @DisplayName("Успешное обновление существующего блюда")
        void shouldUpdateExistingDish() throws Exception {
            when(dishService.update(eq(DISH_ID), any(DishUpdateDTO.class)))
                    .thenReturn(Optional.of(sampleDish));

            mockMvc.perform(put("/api/dishes/{id}", DISH_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validUpdateDTO)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id", is(DISH_ID)));
        }

        @Test
        @DisplayName("Должен вернуть 404 при обновлении несуществующего блюда")
        void shouldReturnNotFoundWhenDishNotExists() throws Exception {
            when(dishService.update(eq("nonexistent"), any(DishUpdateDTO.class)))
                    .thenReturn(Optional.empty());

            mockMvc.perform(put("/api/dishes/{id}", "nonexistent")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validUpdateDTO)))
                    .andExpect(status().isNotFound());
        }

        @ParameterizedTest
        @MethodSource("invalidUpdateDtos")
        @DisplayName("Должен вернуть 400 при невалидных полях обновления")
        void shouldReturnBadRequestForInvalidUpdateData(DishUpdateDTO invalidDto) throws Exception {
            mockMvc.perform(put("/api/dishes/{id}", DISH_ID)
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
            doNothing().when(dishService).delete(DISH_ID);

            mockMvc.perform(delete("/api/dishes/{id}", DISH_ID))
                    .andExpect(status().isNoContent());

            verify(dishService, times(1)).delete(DISH_ID);
        }

        @Test
        @DisplayName("Должен вернуть 404 при удалении несуществующего блюда")
        void shouldReturnNotFoundWhenDeletingNonExistentDish() throws Exception {
            doThrow(new DishNotFoundException("Not found")).when(dishService).delete("nonexistent");

            mockMvc.perform(delete("/api/dishes/{id}", "nonexistent"))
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
            MockMultipartFile photo1 = new MockMultipartFile("photos", "photo1.jpg",
                    MediaType.IMAGE_JPEG_VALUE, "image1".getBytes());
            MockMultipartFile photo2 = new MockMultipartFile("photos", "photo2.png",
                    MediaType.IMAGE_PNG_VALUE, "image2".getBytes());

            List<String> expectedUrls = List.of("http://example.com/photo1.jpg", "http://example.com/photo2.png");
            when(dishService.uploadPhotos(eq(DISH_ID), anyList())).thenReturn(expectedUrls);
            doNothing().when(dishService).addPhotoUrls(eq(DISH_ID), eq(expectedUrls));

            mockMvc.perform(multipart("/api/dishes/{id}/photos", DISH_ID)
                            .file(photo1)
                            .file(photo2))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.urls", hasSize(2)))
                    .andExpect(jsonPath("$.urls[0]", is(expectedUrls.get(0))));
        }

        @Test
        @DisplayName("Должен вернуть 404 при загрузке фото для несуществующего блюда")
        void shouldReturnNotFoundWhenDishNotFound() throws Exception {
            MockMultipartFile photo = new MockMultipartFile("photos", "photo.jpg",
                    MediaType.IMAGE_JPEG_VALUE, "image".getBytes());
            when(dishService.uploadPhotos(eq("nonexistent"), anyList()))
                    .thenThrow(new DishNotFoundException("Not found"));

            mockMvc.perform(multipart("/api/dishes/{id}/photos", "nonexistent")
                            .file(photo))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("Должен вернуть ошибку при пустом списке файлов (граничный случай)")
        void shouldReturnBadRequestWhenNoFiles() throws Exception {
            mockMvc.perform(multipart("/api/dishes/{id}/photos", DISH_ID))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("DELETE /api/dishes/{id}/photos/{filename}")
    class DeletePhotoTests {

        @Test
        @DisplayName("Успешное удаление фотографии")
        void shouldDeletePhotoSuccessfully() throws Exception {
            String filename = "photo.jpg";
            doNothing().when(dishService).removePhotoUrl(DISH_ID, filename);
            doNothing().when(fileStorageService).deleteFile("dishes", DISH_ID, filename);

            mockMvc.perform(delete("/api/dishes/{id}/photos/{filename}", DISH_ID, filename))
                    .andExpect(status().isNoContent());

            verify(dishService).removePhotoUrl(DISH_ID, filename);
            verify(fileStorageService).deleteFile("dishes", DISH_ID, filename);
        }

        @Test
        @DisplayName("Должен вернуть 404, если блюдо не найдено")
        void shouldReturnNotFoundWhenDishNotFound() throws Exception {
            doThrow(new DishNotFoundException("Not found")).when(dishService).removePhotoUrl(anyString(), anyString());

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
                    new DishCompositionDTO("prod1", 100.0)
            );

            DishService.CalculatedMacros macros = new DishService.CalculatedMacros(250.0, 10.0, 15.0, 20.0);
            when(dishService.calculateMacros(composition)).thenReturn(macros);

            mockMvc.perform(post("/api/dishes/calculate-macros")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(composition)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.calories", is(250.0)))
                    .andExpect(jsonPath("$.protein", is(10.0)));
        }

        @Test
        @DisplayName("Должен вернуть 400, если продукт в составе не найден")
        void shouldReturnBadRequestWhenProductNotFound() throws Exception {
            List<DishCompositionDTO> composition = List.of(
                    new DishCompositionDTO("unknown", 1.0)
            );
            when(dishService.calculateMacros(composition)).thenThrow(new ProductNotFoundException("Not found"));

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
            List<DishCompositionDTO> composition = List.of(
                    new DishCompositionDTO("prod1", 100.0)
            );
            DishService.FlagAvailability availability = new DishService.FlagAvailability(
                    true, true, true
            );
            when(dishService.checkFlagAvailability(composition)).thenReturn(availability);

            mockMvc.perform(post("/api/dishes/check-flags")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(composition)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.vegan", is(true)));
        }

        @Test
        @DisplayName("Должен вернуть 400, если продукт не найден")
        void shouldReturnBadRequestWhenProductNotFound() throws Exception {
            List<DishCompositionDTO> composition = List.of(
                    new DishCompositionDTO("unknown", 1.0)
            );
            when(dishService.checkFlagAvailability(composition))
                    .thenThrow(new ProductNotFoundException("Not found"));

            mockMvc.perform(post("/api/dishes/check-flags")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(composition)))
                    .andExpect(status().isBadRequest());
        }
    }
}