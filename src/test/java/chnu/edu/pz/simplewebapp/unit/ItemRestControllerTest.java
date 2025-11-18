package chnu.edu.pz.simplewebapp.unit;

import chnu.edu.pz.simplewebapp.controller.ItemRestController;
import chnu.edu.pz.simplewebapp.model.Item;
import chnu.edu.pz.simplewebapp.service.ItemService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ItemRestController.class) // Вказуємо Spring завантажити тільки наш контролер
class ItemRestControllerTest {

    @Autowired
    private MockMvc mockMvc; // Дозволяє виконувати "фальшиві" HTTP-запити

    @MockBean
    private ItemService itemService; // Створює "заглушку" (mock) для сервісу

    @Autowired
    private ObjectMapper objectMapper; // Для перетворення об'єктів в JSON

    private Item item1;
    private Item item2;

    @BeforeEach
    void setUp() {
        // Готуємо тестові дані
        item1 = new Item("1", "name1", "001", "d1");
        item2 = new Item("2", "name2", "002", "d2");
    }

    @Test
    void testHello() throws Exception {
        mockMvc.perform(get("/api/v1/items/hello"))
                .andExpect(status().isOk())
                .andExpect(content().string("hello from rest controller"));
    }

    @Test
    void testGetAllItems() throws Exception {
        // Налаштовуємо Mock: що має повернути itemService.getItems()
        when(itemService.getItems()).thenReturn(List.of(item1, item2));

        // Виконуємо запит
        mockMvc.perform(get("/api/v1/items/"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2))) // Перевіряємо, що в масиві 2 елементи
                .andExpect(jsonPath("$[0].name", is("name1")))
                .andExpect(jsonPath("$[1].id", is("2")));
    }

    @Test
    void testGetAOneItem() throws Exception {
        // Налаштовуємо Mock
        when(itemService.getItem("1")).thenReturn(item1);

        // Виконуємо запит
        mockMvc.perform(get("/api/v1/items/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is("1")))
                .andExpect(jsonPath("$.name", is("name1")));
    }
    
    @Test
    void testCreateItem() throws Exception {
        // Коли сервіс викликають з БУДЬ-ЯКИМ Item, він має повернути item1
        when(itemService.create(any(Item.class))).thenReturn(item1);

        mockMvc.perform(post("/api/v1/items/")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(item1))) // Перетворюємо об'єкт в JSON
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is("1")));
    }

    @Test
    void testUpdateItem() throws Exception {
        Item updatedItem = new Item("1", "updated name", "001", "d1");
        // Налаштовуємо Mock
        when(itemService.update(any(Item.class))).thenReturn(updatedItem);

        mockMvc.perform(put("/api/v1/items/")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatedItem)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("updated name")));
    }

    @Test
    void testDeleteAOneItem() throws Exception {
        // Mock для методів, що повертають void
        doNothing().when(itemService).delete("1");

        mockMvc.perform(delete("/api/v1/items/1"))
                .andExpect(status().isOk());
    }
}