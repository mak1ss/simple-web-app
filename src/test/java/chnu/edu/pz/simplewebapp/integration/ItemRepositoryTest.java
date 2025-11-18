package chnu.edu.pz.simplewebapp.integration;

import chnu.edu.pz.simplewebapp.model.Item;
import chnu.edu.pz.simplewebapp.repository.ItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.mongo.DataMongoTest;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@DataMongoTest
class ItemRepositoryTest {

    @Container
    public static MongoDBContainer mongoDBContainer = new MongoDBContainer("mongo:6.0.4");

    @DynamicPropertySource
    static void setProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", mongoDBContainer::getReplicaSetUrl);
    }

    @Autowired
    private ItemRepository itemRepository;

    private Item item1;
    private Item item2;

    @BeforeEach
    void setUp() {
        // Гарантуємо чисту базу даних перед кожним тестом
        itemRepository.deleteAll();

        // Готуємо тестові дані
        item1 = new Item("1", "name1", "001", "d1");
        item2 = new Item("2", "name2", "002", "d2");
    }

    @Test
    @DisplayName("1. save(): має зберігати новий елемент")
    void testSave_ShouldCreateNewItem() {
        Item savedItem = itemRepository.save(item1);

        assertThat(savedItem).isNotNull();
        assertThat(savedItem.getId()).isEqualTo("1");
        assertThat(itemRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("2. save(): має генерувати ID, якщо він null")
    void testSave_ShouldGenerateId_WhenIdIsNull() {
        // Створюємо Item БЕЗ ID
        Item newItem = new Item(null, "newItem", "003", "d3");
        
        Item savedItem = itemRepository.save(newItem);

        // Перевіряємо, що Mongo згенерував ID
        assertThat(savedItem.getId()).isNotNull().isNotBlank();
        assertThat(savedItem.getName()).isEqualTo("newItem");
    }

    @Test
    @DisplayName("3. save(): має оновлювати існуючий елемент")
    void testSave_ShouldUpdateExistingItem() {
        // Спочатку створюємо
        itemRepository.save(item1);

        // Потім модифікуємо
        item1.setName("Updated Name");
        Item updatedItem = itemRepository.save(item1);

        // Перевіряємо
        assertThat(updatedItem.getName()).isEqualTo("Updated Name");
        // Переконуємось, що кількість записів не змінилась (тобто це було оновлення, а не створення)
        assertThat(itemRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("4. findById(): має знаходити елемент за існуючим ID")
    void testFindById_ShouldReturnItem_WhenExists() {
        itemRepository.save(item1);

        Optional<Item> found = itemRepository.findById("1");

        assertThat(found).isPresent();
        assertThat(found.get().getId()).isEqualTo("1");
    }

    @Test
    @DisplayName("5. findById(): має повертати 'empty', якщо ID не існує")
    void testFindById_ShouldReturnEmpty_WhenNotExists() {
        Optional<Item> found = itemRepository.findById("non-existing-id");

        assertThat(found).isNotPresent();
    }

    @Test
    @DisplayName("6. findAll(): має повертати всі елементи")
    void testFindAll_ShouldReturnAllItems() {
        itemRepository.save(item1);
        itemRepository.save(item2);

        List<Item> items = itemRepository.findAll();

        assertThat(items).hasSize(2);
        assertThat(items).containsExactlyInAnyOrder(item1, item2);
    }

    @Test
    @DisplayName("7. findAll(): має повертати порожній список, якщо база порожня")
    void testFindAll_ShouldReturnEmptyList_WhenNoItems() {
        List<Item> items = itemRepository.findAll();

        assertThat(items).isEmpty();
    }

    @Test
    @DisplayName("8. count(): має повертати правильну кількість документів")
    void testCount_ShouldReturnCorrectCount() {
        assertThat(itemRepository.count()).isEqualTo(0);
        
        itemRepository.save(item1);
        assertThat(itemRepository.count()).isEqualTo(1);

        itemRepository.save(item2);
        assertThat(itemRepository.count()).isEqualTo(2);
    }

    @Test
    @DisplayName("9. deleteById(): має видаляти елемент")
    void testDeleteById_ShouldRemoveItem() {
        itemRepository.save(item1);
        // Переконуємось, що він є
        assertThat(itemRepository.count()).isEqualTo(1);

        // Видаляємо
        itemRepository.deleteById("1");

        // Перевіряємо, що його немає
        assertThat(itemRepository.count()).isEqualTo(0);
        assertThat(itemRepository.findById("1")).isNotPresent();
    }

    @Test
    @DisplayName("10. existsById(): має повертати true/false коректно")
    void testExistsById_ShouldReturnCorrectBoolean() {
        itemRepository.save(item1);

        // Перевірки
        assertThat(itemRepository.existsById("1")).isTrue();
        assertThat(itemRepository.existsById("2")).isFalse();
        assertThat(itemRepository.existsById("non-existing-id")).isFalse();
    }
}