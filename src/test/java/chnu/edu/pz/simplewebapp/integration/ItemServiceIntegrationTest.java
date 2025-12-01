package chnu.edu.pz.simplewebapp.integration;

import chnu.edu.pz.simplewebapp.model.Item;
import chnu.edu.pz.simplewebapp.repository.ItemRepository;
import chnu.edu.pz.simplewebapp.service.ItemService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.NoSuchElementException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Testcontainers
@SpringBootTest // Завантажуємо повний контекст, щоб перевірити реальні біни Service + Repository
class ItemServiceIntegrationTest {

    @Container
    public static MongoDBContainer mongoDBContainer = new MongoDBContainer("mongo:6.0.4");

    @DynamicPropertySource
    static void setProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", mongoDBContainer::getReplicaSetUrl);
    }

    @Autowired
    private ItemService itemService; // Це справжній сервіс

    @Autowired
    private ItemRepository itemRepository; // Це для перевірки стану бази

    @BeforeEach
    void setUp() {
        itemRepository.deleteAll(); // Чиста база перед кожним тестом
    }

    // --- 1. Тести на створення (Create) ---

    @Test
    @DisplayName("1. create: має зберегти Item в реальну БД")
    void testCreate_ShouldPersistToDatabase() {
        Item newItem = new Item("101", "Integration Item", "CODE", "Desc");

        Item created = itemService.create(newItem);

        assertThat(created).isNotNull();
        // Перевіряємо, що запис дійсно є в базі через репозиторій
        assertThat(itemRepository.findById("101")).isPresent();
        assertThat(itemRepository.findById("101").get().getName()).isEqualTo("Integration Item");
    }

    @Test
    @DisplayName("2. create: має згенерувати ID, якщо передано null")
    void testCreate_ShouldGenerateId_WhenIdIsNull() {
        Item itemWithoutId = new Item(null, "Auto ID Item", "GEN", "Desc");

        Item created = itemService.create(itemWithoutId);

        assertThat(created.getId()).isNotNull().isNotBlank();
        assertThat(itemRepository.existsById(created.getId())).isTrue();
    }

    // --- 2. Тести на читання (Read) ---

    @Test
    @DisplayName("3. getItems: має повернути всі елементи з БД")
    void testGetItems_ShouldReturnAllItems() {
        itemRepository.save(new Item("1", "A", "A", "A"));
        itemRepository.save(new Item("2", "B", "B", "B"));

        List<Item> items = itemService.getItems();

        assertThat(items).hasSize(2);
        assertThat(items).extracting(Item::getName).containsExactlyInAnyOrder("A", "B");
    }

    @Test
    @DisplayName("4. getItem: має знайти конкретний елемент")
    void testGetItem_ShouldReturnCorrectItem() {
        itemRepository.save(new Item("555", "Target", "T", "T"));

        Item found = itemService.getItem("555");

        assertThat(found).isNotNull();
        assertThat(found.getName()).isEqualTo("Target");
    }

    @Test
    @DisplayName("5. getItem: має викинути помилку, якщо елемента немає в БД")
    void testGetItem_ShouldThrowException_WhenNotFoundInDb() {
        // База порожня
        assertThrows(NoSuchElementException.class, () -> itemService.getItem("999"));
    }

    // --- 3. Тести на оновлення (Update) ---

    @Test
    @DisplayName("6. update: має змінити дані в БД")
    void testUpdate_ShouldModifyDatabase() {
        itemRepository.save(new Item("10", "Old Name", "Old", "Old"));

        Item toUpdate = new Item("10", "New Name", "New", "New");
        itemService.update(toUpdate);

        Item fromDb = itemRepository.findById("10").orElseThrow();
        assertThat(fromDb.getName()).isEqualTo("New Name");
        assertThat(fromDb.getCode()).isEqualTo("New");
    }

    @Test
    @DisplayName("7. update: має повернути null і не чіпати БД, якщо ID null")
    void testUpdate_ShouldIgnoreItemWithNullId() {
        long initialCount = itemRepository.count();
        Item invalidItem = new Item(null, "Ghost", "G", "G");

        Item result = itemService.update(invalidItem);

        assertThat(result).isNull();
        assertThat(itemRepository.count()).isEqualTo(initialCount);
    }

    @Test
    @DisplayName("8. update: працює як 'Upsert' (створює новий), якщо ID задано, але запису немає")
    void testUpdate_ShouldCreate_WhenIdProvidedButNotExists() {
        // У MongoDB метод save() працює як create-or-update. 
        // Цей тест перевіряє, що сервіс дозволяє цю поведінку.
        Item newItem = new Item("777", "Upserted", "UP", "Desc");

        Item result = itemService.update(newItem);

        assertThat(result).isNotNull();
        assertThat(itemRepository.findById("777")).isPresent();
    }

    // --- 4. Тести на видалення (Delete) ---

    @Test
    @DisplayName("9. delete: має фізично видалити запис з БД")
    void testDelete_ShouldRemoveFromDb() {
        itemRepository.save(new Item("del-1", "To Delete", "D", "D"));

        itemService.delete("del-1");

        assertThat(itemRepository.findById("del-1")).isEmpty();
    }

    @Test
    @DisplayName("10. delete: не повинен падати, якщо видаляємо неіснуючий ID")
    void testDelete_ShouldBeIdempotent() {
        // Видалення того, чого немає
        itemService.delete("non-existent-id");

        // Тест проходить, якщо не вилетів Exception. 
        // Додатково переконаємось, що база лишилась порожньою.
        assertThat(itemRepository.count()).isEqualTo(0);
    }
}