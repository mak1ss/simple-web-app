package chnu.edu.pz.simplewebapp.integration;

import chnu.edu.pz.simplewebapp.model.Item;
import chnu.edu.pz.simplewebapp.repository.ItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ItemRestControllerIntegrationTest {

    @Container
    public static MongoDBContainer mongoDBContainer = new MongoDBContainer("mongo:6.0.4");

    @DynamicPropertySource
    static void setProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", mongoDBContainer::getReplicaSetUrl);
    }

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ItemRepository itemRepository; // Прямий доступ до репо для налаштування/перевірки

    private String baseUrl;

    @BeforeEach
    void setUp() {
        // Очищуємо базу даних перед КОЖНИМ тестом, щоб тести не впливали один на одного
        itemRepository.deleteAll();

        // Налаштовуємо базовий URL з випадковим портом
        baseUrl = "http://localhost:" + port + "/api/v1/items/";

        // Додаємо початкові дані для тестів
        itemRepository.saveAll(List.of(
                new Item("1", "name1", "001", "d1"),
                new Item("2", "name2", "002", "d2")
        ));
    }

    @Test
    void testGetAllItems() {
        // Виконуємо реальний HTTP-запит
        ResponseEntity<Item[]> response = restTemplate
                .getForEntity(baseUrl, Item[].class);

        // Перевіряємо
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody()).hasSize(2);
        assertThat(response.getBody()[0].getName()).isEqualTo("name1");
    }

    @Test
    void testGetOneItem() {
        ResponseEntity<Item> response = restTemplate
                .getForEntity(baseUrl + "1", Item.class);
        
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getId()).isEqualTo("1");
    }

    @Test
    void testCreateItem() {
        Item newItem = new Item("3", "newItem", "003", "d3");

        // Виконуємо POST
        ResponseEntity<Item> response = restTemplate
                .postForEntity(baseUrl, newItem, Item.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getId()).isEqualTo("3");

        // Найголовніше: перевіряємо, чи з'явився запис у *реальній* базі даних
        assertThat(itemRepository.findById("3")).isPresent();
        assertThat(itemRepository.findById("3").get().getName()).isEqualTo("newItem");
    }

    @Test
    void testUpdateItem() {
        Item updatedItem = new Item("1", "updatedName", "001", "d1-updated");

        // PUT-запит
        ResponseEntity<Item> response = restTemplate.exchange(baseUrl, 
                HttpMethod.PUT, 
                new org.springframework.http.HttpEntity<>(updatedItem), 
                Item.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getName()).isEqualTo("updatedName");

        // Перевіряємо в базі
        assertThat(itemRepository.findById("1").get().getName()).isEqualTo("updatedName");
    }

    @Test
    void testDeleteItem() {
        // Переконуємось, що item 2 існує
        assertThat(itemRepository.findById("2")).isPresent();

        // Виконуємо DELETE
        restTemplate.delete(baseUrl + "2");

        // Перевіряємо, що він зник з бази даних
        assertThat(itemRepository.findById("2")).isNotPresent();
        // Перевіряємо, що інший item залишився
        assertThat(itemRepository.findById("1")).isPresent();
    }

    @Test
    void testHello() {
        ResponseEntity<String> response = restTemplate.getForEntity(baseUrl + "hello", String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo("hello from rest controller");
    }
}