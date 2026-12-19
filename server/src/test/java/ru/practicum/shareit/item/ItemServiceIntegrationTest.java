package ru.practicum.shareit.item;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.practicum.shareit.booking.Booking;
import ru.practicum.shareit.booking.BookingRepository;
import ru.practicum.shareit.booking.BookingStatus;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.CommentResponseDto;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.dto.ItemResponseDto;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.request.ItemRequest;
import ru.practicum.shareit.request.ItemRequestRepository;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserRepository;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ItemServiceIntegrationTest {

    @Autowired
    private ItemService itemService;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ItemRequestRepository requestRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private EntityManager entityManager;

    private User owner;
    private User booker;

    @BeforeEach
    void setUp() {
        owner = saveUser("Лиза", "owner@example.com");
        booker = saveUser("Женя", "booker@example.com");
    }

    @Test
    void shouldCreateItemWithoutRequest() {
        ItemDto result = itemService.create(owner.getId(), itemDto());

        assertNotNull(result.getId());
        assertNull(result.getRequestId());

        reloadFromDatabase();

        Item saved = itemRepository.findById(result.getId()).orElseThrow();
        assertEquals("Дрель", saved.getName());
        assertEquals("Ударная дрель", saved.getDescription());
        assertEquals(Boolean.TRUE, saved.getAvailable());
        assertEquals(owner.getId(), saved.getOwner().getId());
        assertNull(saved.getRequest());
    }

    @Test
    void shouldCreateItemForRequest() {
        ItemRequest request = new ItemRequest();
        request.setDescription("Нужна дрель");
        request.setRequestor(booker);
        request.setCreated(LocalDateTime.now().withNano(0));
        request = requestRepository.save(request);

        Long requestId = request.getId();
        ItemDto dto = itemDto();
        dto.setRequestId(requestId);

        ItemDto result = itemService.create(owner.getId(), dto);

        assertEquals(requestId, result.getRequestId());

        reloadFromDatabase();

        Item saved = itemRepository.findById(result.getId()).orElseThrow();
        assertEquals(requestId, saved.getRequest().getId());
    }

    @Test
    void shouldRejectCreationForUnknownOwner() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> itemService.create(-1L, itemDto()));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void shouldRejectCreationForUnknownRequest() {
        ItemDto dto = itemDto();
        dto.setRequestId(-1L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> itemService.create(owner.getId(), dto));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void shouldUpdateOnlyProvidedFields() {
        Item item = saveItem(owner, "Дрель", "Ударная дрель", true);

        ItemDto update = new ItemDto();
        update.setAvailable(false);

        itemService.update(owner.getId(), item.getId(), update);

        reloadFromDatabase();

        Item saved = itemRepository.findById(item.getId()).orElseThrow();
        assertEquals("Дрель", saved.getName());
        assertEquals("Ударная дрель", saved.getDescription());
        assertEquals(Boolean.FALSE, saved.getAvailable());
    }

    @Test
    void shouldUpdateNameAndDescription() {
        Item item = saveItem(owner, "Дрель", "Ударная дрель", true);

        ItemDto update = new ItemDto();
        update.setName("Шуруповёрт");
        update.setDescription("Аккумуляторный");

        itemService.update(owner.getId(), item.getId(), update);

        reloadFromDatabase();

        Item saved = itemRepository.findById(item.getId()).orElseThrow();
        assertEquals("Шуруповёрт", saved.getName());
        assertEquals("Аккумуляторный", saved.getDescription());
        assertEquals(Boolean.TRUE, saved.getAvailable());
    }

    @Test
    void shouldRejectUpdateByAnotherUser() {
        Item item = saveItem(owner, "Дрель", "Ударная дрель", true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> itemService.update(
                        booker.getId(), item.getId(), new ItemDto()));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void shouldRejectUpdateOfUnknownItem() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> itemService.update(owner.getId(), -1L, new ItemDto()));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void shouldSearchAvailableItemsByNameAndDescriptionIgnoringCase() {
        Item byName = saveItem(owner, "ДРЕЛЬ", "Инструмент", true);
        Item byDescription = saveItem(owner, "Инструмент", "Ударная Дрель", true);
        saveItem(owner, "Дрель", "Недоступная", false);
        saveItem(owner, "Лестница", "Складная", true);

        reloadFromDatabase();

        List<Long> result = itemService.search("дрЕлЬ").stream()
                .map(ItemDto::getId)
                .toList();

        assertEquals(2, result.size());
        assertTrue(result.contains(byName.getId()));
        assertTrue(result.contains(byDescription.getId()));
    }

    @Test
    void shouldReturnEmptySearchForBlankText() {
        saveItem(owner, "Дрель", "Ударная дрель", true);

        assertTrue(itemService.search(null).isEmpty());
        assertTrue(itemService.search("").isEmpty());
        assertTrue(itemService.search("   ").isEmpty());
    }

    @Test
    void shouldReturnNotFoundForUnknownItem() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> itemService.getById(owner.getId(), -1L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void shouldShowNearestApprovedBookingsOnlyToOwner() {
        Item item = saveItem(owner, "Дрель", "Ударная дрель", true);
        LocalDateTime now = LocalDateTime.now().withNano(0);

        saveBooking(item, booker, now.minusDays(6),
                now.minusDays(5), BookingStatus.APPROVED);
        Booking last = saveBooking(item, booker, now.minusDays(3),
                now.minusDays(2), BookingStatus.APPROVED);
        Booking next = saveBooking(item, booker, now.plusDays(2),
                now.plusDays(3), BookingStatus.APPROVED);
        saveBooking(item, booker, now.plusDays(5),
                now.plusDays(6), BookingStatus.APPROVED);

        saveBooking(item, booker, now.minusDays(1),
                now.plusDays(1), BookingStatus.REJECTED);
        saveBooking(item, booker, now.plusHours(1),
                now.plusDays(1), BookingStatus.WAITING);

        reloadFromDatabase();

        ItemResponseDto ownerResult =
                itemService.getById(owner.getId(), item.getId());

        assertEquals(last.getId(), ownerResult.getLastBooking().getId());
        assertEquals(booker.getId(), ownerResult.getLastBooking().getBookerId());
        assertEquals(next.getId(), ownerResult.getNextBooking().getId());

        ItemResponseDto otherResult =
                itemService.getById(booker.getId(), item.getId());

        assertNull(otherResult.getLastBooking());
        assertNull(otherResult.getNextBooking());
    }

    @Test
    void shouldReturnOwnerItemsWithTheirOwnBookingsAndComments() {
        Item first = saveItem(owner, "Дрель", "Ударная", true);
        Item second = saveItem(owner, "Лестница", "Складная", true);
        saveItem(booker, "Чужая вещь", "Описание", true);

        LocalDateTime now = LocalDateTime.now().withNano(0);
        Booking last = saveBooking(first, booker, now.minusDays(3),
                now.minusDays(2), BookingStatus.APPROVED);
        Booking next = saveBooking(first, booker, now.plusDays(2),
                now.plusDays(3), BookingStatus.APPROVED);

        saveComment(first, booker, "Отзыв о дрели");

        reloadFromDatabase();

        List<ItemResponseDto> result = itemService.getByOwnerId(owner.getId());
        assertEquals(2, result.size());

        ItemResponseDto firstResult = result.stream()
                .filter(dto -> dto.getId().equals(first.getId()))
                .findFirst()
                .orElseThrow();
        ItemResponseDto secondResult = result.stream()
                .filter(dto -> dto.getId().equals(second.getId()))
                .findFirst()
                .orElseThrow();

        assertEquals(last.getId(), firstResult.getLastBooking().getId());
        assertEquals(next.getId(), firstResult.getNextBooking().getId());
        assertEquals(1, firstResult.getComments().size());
        assertEquals("Отзыв о дрели", firstResult.getComments().get(0).getText());

        assertNull(secondResult.getLastBooking());
        assertNull(secondResult.getNextBooking());
        assertTrue(secondResult.getComments().isEmpty());
    }

    @Test
    void shouldReturnEmptyListForOwnerWithoutItems() {
        assertTrue(itemService.getByOwnerId(owner.getId()).isEmpty());
    }

    @Test
    void shouldRejectOwnerListForUnknownUser() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> itemService.getByOwnerId(-1L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void shouldSaveCommentAfterCompletedApprovedBooking() {
        Item item = saveItem(owner, "Дрель", "Ударная дрель", true);
        LocalDateTime now = LocalDateTime.now().withNano(0);
        saveBooking(item, booker, now.minusDays(3),
                now.minusDays(2), BookingStatus.APPROVED);

        CommentDto dto = commentDto();

        CommentResponseDto result =
                itemService.addComment(booker.getId(), item.getId(), dto);

        assertNotNull(result.getId());
        assertNotNull(result.getCreated());
        assertEquals("Хорошая дрель", result.getText());
        assertEquals("Женя", result.getAuthorName());

        reloadFromDatabase();

        Comment saved = commentRepository.findById(result.getId()).orElseThrow();
        assertEquals(item.getId(), saved.getItem().getId());
        assertEquals(booker.getId(), saved.getAuthor().getId());
        assertEquals("Хорошая дрель", saved.getText());

        ItemResponseDto viewed =
                itemService.getById(booker.getId(), item.getId());
        assertEquals(1, viewed.getComments().size());
        assertEquals(result.getId(), viewed.getComments().get(0).getId());
        assertNull(viewed.getLastBooking());
        assertNull(viewed.getNextBooking());
    }

    @Test
    void shouldRejectCommentWithoutBooking() {
        Item item = saveItem(owner, "Дрель", "Ударная дрель", true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> itemService.addComment(
                        booker.getId(), item.getId(), commentDto()));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void shouldRejectCommentBeforeBookingEnds() {
        Item item = saveItem(owner, "Дрель", "Ударная дрель", true);
        LocalDateTime now = LocalDateTime.now().withNano(0);
        saveBooking(item, booker, now.minusDays(1),
                now.plusDays(1), BookingStatus.APPROVED);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> itemService.addComment(
                        booker.getId(), item.getId(), commentDto()));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @ParameterizedTest
    @EnumSource(value = BookingStatus.class,
            names = {"WAITING", "REJECTED", "CANCELED"})
    void shouldRejectCommentForUnapprovedBooking(BookingStatus status) {
        Item item = saveItem(owner, "Дрель", "Ударная дрель", true);
        LocalDateTime now = LocalDateTime.now().withNano(0);
        saveBooking(item, booker, now.minusDays(3), now.minusDays(2), status);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> itemService.addComment(
                        booker.getId(), item.getId(), commentDto()));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void shouldRejectCommentFromAnotherBooker() {
        Item item = saveItem(owner, "Дрель", "Ударная дрель", true);
        LocalDateTime now = LocalDateTime.now().withNano(0);
        saveBooking(item, owner, now.minusDays(3),
                now.minusDays(2), BookingStatus.APPROVED);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> itemService.addComment(
                        booker.getId(), item.getId(), commentDto()));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void shouldRejectCommentForAnotherItem() {
        Item booked = saveItem(owner, "Дрель", "Ударная", true);
        Item other = saveItem(owner, "Лестница", "Складная", true);
        LocalDateTime now = LocalDateTime.now().withNano(0);
        saveBooking(booked, booker, now.minusDays(3),
                now.minusDays(2), BookingStatus.APPROVED);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> itemService.addComment(
                        booker.getId(), other.getId(), commentDto()));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void shouldRejectCommentFromUnknownUser() {
        Item item = saveItem(owner, "Дрель", "Ударная дрель", true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> itemService.addComment(-1L, item.getId(), commentDto()));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void shouldRejectCommentForUnknownItem() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> itemService.addComment(booker.getId(), -1L, commentDto()));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    private User saveUser(String name, String email) {
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        return userRepository.save(user);
    }

    private ItemDto itemDto() {
        ItemDto dto = new ItemDto();
        dto.setName("Дрель");
        dto.setDescription("Ударная дрель");
        dto.setAvailable(true);
        return dto;
    }

    private Item saveItem(
            User itemOwner, String name, String description, boolean available) {
        Item item = new Item();
        item.setOwner(itemOwner);
        item.setName(name);
        item.setDescription(description);
        item.setAvailable(available);
        return itemRepository.save(item);
    }

    private Booking saveBooking(
            Item item, User user, LocalDateTime start,
            LocalDateTime end, BookingStatus status) {
        Booking booking = new Booking();
        booking.setItem(item);
        booking.setBooker(user);
        booking.setStart(start);
        booking.setEnd(end);
        booking.setStatus(status);
        return bookingRepository.save(booking);
    }

    private void saveComment(Item item, User author, String text) {
        Comment comment = new Comment();
        comment.setItem(item);
        comment.setAuthor(author);
        comment.setText(text);
        comment.setCreated(LocalDateTime.now().withNano(0));
        commentRepository.save(comment);
    }

    private CommentDto commentDto() {
        CommentDto dto = new CommentDto();
        dto.setText("Хорошая дрель");
        return dto;
    }

    private void reloadFromDatabase() {
        entityManager.flush();
        entityManager.clear();
    }
}