package ru.practicum.shareit.request;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.practicum.shareit.item.ItemService;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.request.dto.ItemRequestItemDto;
import ru.practicum.shareit.request.dto.ItemRequestResponseDto;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserRepository;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class ItemRequestServiceIntegrationTest {

    @Autowired
    private ItemRequestService itemRequestService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ItemService itemService;

    @Test
    void shouldCreateRequest() {
        User user = new User();
        user.setName("Лиза");
        user.setEmail("eliz-st@ya.ru");
        User savedUser = userRepository.save(user);

        ItemRequestDto requestDto = new ItemRequestDto();
        requestDto.setDescription("Нужна дрель");

        ItemRequestResponseDto result = itemRequestService.create(savedUser.getId(), requestDto);

        assertEquals("Нужна дрель", result.getDescription());

        assertNotNull(result.getId());
    }

    @Test
    void shouldThrowWhenCreatingRequestForUnknownUser() {
        ItemRequestDto requestDto = new ItemRequestDto();
        requestDto.setDescription("Нужна лестница");

        assertThrows(ResponseStatusException.class, () -> itemRequestService.create(-1L, requestDto));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> itemRequestService.create(-1L, requestDto));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void shouldReturnOnlyOwnRequest() {
        User firstUser = new User();
        firstUser.setName("Лиза");
        firstUser.setEmail("eliz-st@ya.ru");
        User secondUser = new User();
        secondUser.setName("Женя");
        secondUser.setEmail("jenya@ya.ru");

        firstUser = userRepository.save(firstUser);
        secondUser = userRepository.save(secondUser);

        ItemRequestDto firstRequestDto = new ItemRequestDto();
        firstRequestDto.setDescription("Нужна дрель");

        ItemRequestDto secondRequestDto = new ItemRequestDto();
        secondRequestDto.setDescription("Нужна лестница");

        ItemRequestResponseDto firstRequest = itemRequestService.create(firstUser.getId(), firstRequestDto);
        itemRequestService.create(secondUser.getId(), secondRequestDto);

        List<ItemRequestResponseDto> result = itemRequestService.getOwnRequests(firstUser.getId());

        assertEquals(1, result.size());

        assertEquals(firstRequest.getId(), result.get(0).getId());
    }

    @Test
    void shouldReturnOnlyOtherRequests() {
        User firstUser = new User();
        firstUser.setName("Лиза");
        firstUser.setEmail("eliz-st@ya.ru");
        User secondUser = new User();
        secondUser.setName("Женя");
        secondUser.setEmail("jenya@ya.ru");

        firstUser = userRepository.save(firstUser);
        secondUser = userRepository.save(secondUser);

        ItemRequestDto firstRequestDto = new ItemRequestDto();
        firstRequestDto.setDescription("Нужна дрель");

        ItemRequestDto secondRequestDto = new ItemRequestDto();
        secondRequestDto.setDescription("Нужна лестница");

        itemRequestService.create(firstUser.getId(), firstRequestDto);

        ItemRequestResponseDto secondRequest = itemRequestService.create(secondUser.getId(), secondRequestDto);

        List<ItemRequestResponseDto> result = itemRequestService.getOtherRequests(firstUser.getId());

        assertEquals(1, result.size());

        assertEquals(secondRequest.getId(), result.get(0).getId());
    }

    @Test
    void shouldReturnRequestByIdForAnotherUser() {
        User firstUser = new User();
        firstUser.setName("Лиза");
        firstUser.setEmail("eliz-st@ya.ru");
        User secondUser = new User();
        secondUser.setName("Женя");
        secondUser.setEmail("jenya@ya.ru");

        firstUser = userRepository.save(firstUser);
        secondUser = userRepository.save(secondUser);

        ItemRequestDto requestDto = new ItemRequestDto();
        requestDto.setDescription("Нужна дрель");

        ItemRequestResponseDto createdRequest = itemRequestService.create(firstUser.getId(), requestDto);

        ItemRequestResponseDto result = itemRequestService.getById(secondUser.getId(), createdRequest.getId());

        assertEquals(createdRequest.getId(), result.getId());

        assertEquals("Нужна дрель", result.getDescription());
    }

    @Test
    void shouldThrowWhenRequestNotFound() {
        User firstUser = new User();
        firstUser.setName("Лиза");
        firstUser.setEmail("eliz-st@ya.ru");

        firstUser = userRepository.save(firstUser);

        Long userId = firstUser.getId();

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> itemRequestService.getById(userId, -1L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void shouldReturnRequestWithOfferedItem() {
        User firstUser = new User();
        firstUser.setName("Лиза");
        firstUser.setEmail("eliz-st@ya.ru");
        User secondUser = new User();
        secondUser.setName("Женя");
        secondUser.setEmail("jenya@ya.ru");

        firstUser = userRepository.save(firstUser);
        secondUser = userRepository.save(secondUser);

        ItemRequestDto requestDto = new ItemRequestDto();
        requestDto.setDescription("Нужна дрель");

        ItemRequestResponseDto createdRequest = itemRequestService.create(firstUser.getId(), requestDto);

        ItemDto itemDto = new ItemDto();

        itemDto.setName("Дрель");
        itemDto.setDescription("Ударная дрель");
        itemDto.setAvailable(true);
        itemDto.setRequestId(createdRequest.getId());

        ItemDto createdItem = itemService.create(secondUser.getId(), itemDto);

        ItemRequestResponseDto result = itemRequestService.getById(firstUser.getId(), createdRequest.getId());

        assertEquals(1, result.getItems().size());

        assertEquals(createdItem.getId(), result.getItems().get(0).getId());

        assertEquals(secondUser.getId(), result.getItems().get(0).getOwnerId());
    }

}
