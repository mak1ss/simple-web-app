package chnu.edu.pz.simplewebapp.service;

import chnu.edu.pz.simplewebapp.model.Item;
import chnu.edu.pz.simplewebapp.repository.ItemRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.NoSuchElementException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ItemServiceTest {

    @Mock
    private ItemRepository itemRepository; // Ми "мокаємо" залежність

    @InjectMocks
    private ItemService itemService; // Ми вставляємо мок в наш сервіс

    // --- ТЕСТ 1: Успішний пошук (Happy Path) ---
    @Test
    @DisplayName("1. getItem: повинен повертати Item, якщо він знайдений в репозиторії")
    void testGetItem_ShouldReturnItem_WhenExists() {
        String itemId = "123";
        Item expectedItem = new Item(itemId, "Test Name", "001", "Description");
        
        when(itemRepository.findById(itemId)).thenReturn(Optional.of(expectedItem));

        Item actualItem = itemService.getItem(itemId);

        assertThat(actualItem).isNotNull();
        assertThat(actualItem.getId()).isEqualTo(itemId);
        assertThat(actualItem.getName()).isEqualTo("Test Name");
        
        verify(itemRepository, times(1)).findById(itemId);
    }

    @Test
    @DisplayName("2. getItem: повинен кидати NoSuchElementException, якщо Item не знайдено")
    void testGetItem_ShouldThrowException_WhenNotFound() {
        String nonExistentId = "999";
        when(itemRepository.findById(nonExistentId)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> itemService.getItem(nonExistentId));

        verify(itemRepository).findById(nonExistentId);
    }

    // --- ТЕСТ 3: Створення (Verification) ---
    @Test
    @DisplayName("3. create: повинен викликати save у репозиторії та повернути результат")
    void testCreate_ShouldCallSave() {
        Item itemToCreate = new Item(null, "New Item", "CODE", "Desc");
        Item savedItem = new Item("generated-id", "New Item", "CODE", "Desc");

        when(itemRepository.save(itemToCreate)).thenReturn(savedItem);

        Item result = itemService.create(itemToCreate);

        assertThat(result.getId()).isEqualTo("generated-id");
        verify(itemRepository).save(itemToCreate);
    }

    // --- ТЕСТ 4: Логіка оновлення (Validation Logic - Valid Case) ---
    @Test
    @DisplayName("4. update: повинен оновити Item, якщо ID присутній")
    void testUpdate_ShouldSave_WhenIdIsNotNull() {
        Item itemToUpdate = new Item("existing-id", "Updated Name", "001", "D");
        when(itemRepository.save(itemToUpdate)).thenReturn(itemToUpdate);

        Item result = itemService.update(itemToUpdate);

        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo("Updated Name");
        verify(itemRepository).save(itemToUpdate);
    }

    // --- ТЕСТ 5: Логіка оновлення (Validation Logic - Invalid Case) ---
    @Test
    @DisplayName("5. update: повинен повернути null і НЕ викликати репозиторій, якщо ID відсутній")
    void testUpdate_ShouldReturnNull_WhenIdIsNull() {
        Item invalidItem = new Item(null, "No ID Item", "000", "Desc");

        Item result = itemService.update(invalidItem);

        assertThat(result).isNull();

        // verify(..., never()) - гарантує, що метод save НІКОЛИ не був викликаний.
        // Це захищає від випадкового збереження некоректних даних.
        verify(itemRepository, never()).save(any());
    }
}