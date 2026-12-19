package ru.practicum.shareit.booking;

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
import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.item.ItemRepository;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserRepository;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class BookingServiceIntegrationTest {

    @Autowired
    private BookingService bookingService;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private EntityManager entityManager;

    private User owner;
    private User booker;
    private User stranger;
    private Item item;

    @BeforeEach
    void setUp() {
        owner = saveUser("Владелец", "owner@example.com");
        booker = saveUser("Арендатор", "booker@example.com");
        stranger = saveUser("Посторонний", "stranger@example.com");
        item = saveItem(owner);
    }

    @Test
    void shouldCreateWaitingBooking() {
        BookingDto dto = bookingDto(item.getId());

        BookingResponseDto result = bookingService.create(booker.getId(), dto);

        assertNotNull(result.getId());
        assertEquals(BookingStatus.WAITING, result.getStatus());
        assertEquals(item.getId(), result.getItem().getId());
        assertEquals(booker.getId(), result.getBooker().getId());

        entityManager.flush();
        entityManager.clear();

        Booking saved = bookingRepository.findById(result.getId()).orElseThrow();
        assertEquals(dto.getStart(), saved.getStart());
        assertEquals(dto.getEnd(), saved.getEnd());
        assertEquals(BookingStatus.WAITING, saved.getStatus());
    }

    @Test
    void shouldRejectCreationForUnknownUser() {
        BookingDto dto = bookingDto(item.getId());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.create(-1L, dto));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void shouldRejectCreationForUnknownItem() {
        BookingDto dto = bookingDto(-1L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.create(booker.getId(), dto));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void shouldRejectUnavailableItem() {
        item.setAvailable(false);
        BookingDto dto = bookingDto(item.getId());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.create(booker.getId(), dto));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void shouldRejectBookingOwnItem() {
        BookingDto dto = bookingDto(item.getId());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.create(owner.getId(), dto));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void shouldApproveBooking() {
        BookingResponseDto created =
                bookingService.create(booker.getId(), bookingDto(item.getId()));

        BookingResponseDto result =
                bookingService.approve(owner.getId(), created.getId(), true);

        assertEquals(BookingStatus.APPROVED, result.getStatus());

        entityManager.flush();
        entityManager.clear();

        assertEquals(BookingStatus.APPROVED,
                bookingRepository.findById(created.getId())
                        .orElseThrow().getStatus());
    }

    @Test
    void shouldRejectBooking() {
        BookingResponseDto created =
                bookingService.create(booker.getId(), bookingDto(item.getId()));

        BookingResponseDto result =
                bookingService.approve(owner.getId(), created.getId(), false);

        assertEquals(BookingStatus.REJECTED, result.getStatus());

        entityManager.flush();
        entityManager.clear();

        assertEquals(BookingStatus.REJECTED,
                bookingRepository.findById(created.getId())
                        .orElseThrow().getStatus());
    }

    @Test
    void shouldForbidApprovalByAnotherUser() {
        BookingResponseDto created =
                bookingService.create(booker.getId(), bookingDto(item.getId()));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.approve(
                        stranger.getId(), created.getId(), true));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
    }

    @Test
    void shouldRejectRepeatedApproval() {
        BookingResponseDto created =
                bookingService.create(booker.getId(), bookingDto(item.getId()));
        bookingService.approve(owner.getId(), created.getId(), true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.approve(
                        owner.getId(), created.getId(), true));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void shouldReturnNotFoundWhenApprovingUnknownBooking() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.approve(owner.getId(), -1L, true));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void shouldReturnBookingToOwnerAndBooker() {
        BookingResponseDto created =
                bookingService.create(booker.getId(), bookingDto(item.getId()));

        assertEquals(created.getId(),
                bookingService.getById(owner.getId(), created.getId()).getId());
        assertEquals(created.getId(),
                bookingService.getById(booker.getId(), created.getId()).getId());
    }

    @Test
    void shouldDenyViewingByStranger() {
        BookingResponseDto created =
                bookingService.create(booker.getId(), bookingDto(item.getId()));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.getById(stranger.getId(), created.getId()));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void shouldReturnNotFoundForUnknownBooking() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.getById(booker.getId(), -1L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @ParameterizedTest
    @EnumSource(BookingState.class)
    void shouldFilterBookerBookings(BookingState state) {
        LocalDateTime now = LocalDateTime.now();
        List<Long> expectedIds = prepareBookings(now, state);

        // Бронирование другого арендатора не должно попасть в результат.
        saveBooking(item, stranger, now.plusDays(10),
                now.plusDays(11), BookingStatus.WAITING);

        entityManager.flush();
        entityManager.clear();

        List<Long> actualIds = bookingService.getByBookerId(booker.getId(), state)
                .stream()
                .map(BookingResponseDto::getId)
                .toList();

        assertEquals(expectedIds, actualIds);
    }

    @ParameterizedTest
    @EnumSource(BookingState.class)
    void shouldFilterOwnerBookings(BookingState state) {
        LocalDateTime now = LocalDateTime.now();
        List<Long> expectedIds = prepareBookings(now, state);

        // Вещь другого владельца не должна попасть в результат.
        Item otherItem = saveItem(stranger);
        saveBooking(otherItem, booker, now.plusDays(10),
                now.plusDays(11), BookingStatus.WAITING);

        entityManager.flush();
        entityManager.clear();

        List<Long> actualIds = bookingService.getByOwnerId(owner.getId(), state)
                .stream()
                .map(BookingResponseDto::getId)
                .toList();

        assertEquals(expectedIds, actualIds);
    }

    @Test
    void shouldRejectBookerListForUnknownUser() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.getByBookerId(-1L, BookingState.ALL));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void shouldRejectOwnerListForUnknownUser() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.getByOwnerId(-1L, BookingState.ALL));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    private List<Long> prepareBookings(LocalDateTime now, BookingState state) {
        Booking past = saveBooking(item, booker,
                now.minusDays(4), now.minusDays(3), BookingStatus.APPROVED);
        Booking current = saveBooking(item, booker,
                now.minusDays(1), now.plusDays(1), BookingStatus.APPROVED);
        Booking future = saveBooking(item, booker,
                now.plusDays(2), now.plusDays(3), BookingStatus.APPROVED);
        Booking waiting = saveBooking(item, booker,
                now.plusDays(4), now.plusDays(5), BookingStatus.WAITING);
        Booking rejected = saveBooking(item, booker,
                now.plusDays(6), now.plusDays(7), BookingStatus.REJECTED);

        return switch (state) {
            case ALL -> List.of(rejected.getId(), waiting.getId(),
                    future.getId(), current.getId(), past.getId());
            case CURRENT -> List.of(current.getId());
            case PAST -> List.of(past.getId());
            case FUTURE -> List.of(
                    rejected.getId(), waiting.getId(), future.getId());
            case WAITING -> List.of(waiting.getId());
            case REJECTED -> List.of(rejected.getId());
        };
    }

    private Booking saveBooking(
            Item bookedItem, User bookedBy,
            LocalDateTime start, LocalDateTime end, BookingStatus status) {
        Booking booking = new Booking();
        booking.setItem(bookedItem);
        booking.setBooker(bookedBy);
        booking.setStart(start);
        booking.setEnd(end);
        booking.setStatus(status);
        return bookingRepository.save(booking);
    }

    private BookingDto bookingDto(Long itemId) {
        LocalDateTime start = LocalDateTime.now()
                .plusDays(2)
                .withNano(0);

        BookingDto dto = new BookingDto();
        dto.setItemId(itemId);
        dto.setStart(start);
        dto.setEnd(start.plusDays(1));
        return dto;
    }

    private User saveUser(String name, String email) {
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        return userRepository.save(user);
    }

    private Item saveItem(User itemOwner) {
        Item savedItem = new Item();
        savedItem.setName("Дрель");
        savedItem.setDescription("Ударная дрель");
        savedItem.setAvailable(true);
        savedItem.setOwner(itemOwner);
        return itemRepository.save(savedItem);
    }
}