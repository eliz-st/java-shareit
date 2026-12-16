package ru.practicum.shareit.booking;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.item.ItemRepository;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class BookingServiceImpl implements BookingService {

    private final BookingRepository bookingRepository;
    private final ItemRepository itemRepository;
    private final UserRepository userRepository;

    public BookingServiceImpl(BookingRepository bookingRepository, ItemRepository itemRepository,
                              UserRepository userRepository) {
        this.bookingRepository = bookingRepository;
        this.itemRepository = itemRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public BookingResponseDto create(Long userId, BookingDto bookingDto) {
        User booker = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Пользователь с id = " + userId + " не найден"));
        Item item = itemRepository.findById(bookingDto.getItemId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                "Вещь с id = " + bookingDto.getItemId() + " не существует"));

        if (!Boolean.TRUE.equals(item.getAvailable())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Вещь с id = " + bookingDto.getItemId()
                    + " недоступна для аренды");
        }

        if (item.getOwner().getId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Нельзя бронировать собственную вещь");
        }

        LocalDateTime now = LocalDateTime.now();

        if (!bookingDto.getStart().isAfter(now)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Начало бронирования должно быть в будущем");
        }

        if (!bookingDto.getEnd().isAfter(bookingDto.getStart())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Окончание бронирования должно быть позже начала");
        }

        Booking booking = new Booking();
        booking.setItem(item);
        booking.setBooker(booker);
        booking.setStart(bookingDto.getStart());
        booking.setEnd(bookingDto.getEnd());
        booking.setStatus(BookingStatus.WAITING);
        Booking savedBooking = bookingRepository.save(booking);

        return BookingMapper.toDto(savedBooking);
    }

    @Override
    @Transactional
    public BookingResponseDto approve(Long userId, Long bookingId, boolean approved) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Бронирование с id = " + bookingId + " не найдено"));

        if (!booking.getItem().getOwner().getId().equals(userId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Подтвердить бронирование может только владелец вещи");
        }

        if (booking.getStatus() != BookingStatus.WAITING) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Бронирование с id = " + bookingId +
                    " уже рассмотрено");
        }

        if (approved) {
                booking.setStatus(BookingStatus.APPROVED);
            } else {
                booking.setStatus(BookingStatus.REJECTED);
            }

        return BookingMapper.toDto(booking);
    }

    @Override
    public BookingResponseDto getById(Long userId, Long bookingId) {
        Booking booking =  bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Бронирование с id = " + bookingId + " не найдено"));

        boolean isBooker = booking.getBooker().getId().equals(userId);
        boolean isOwner = booking.getItem().getOwner().getId().equals(userId);

        if (!isBooker && !isOwner) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Бронирование с id = " + bookingId
                            + " недоступно пользователю с id = " + userId);
        }

        return BookingMapper.toDto(booking);
    }

    @Override
    public List<BookingResponseDto> getByBookerId(Long userId, BookingState state) {
        userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Пользователь с id = " + userId
                + " не найден"));

        List<Booking> bookings =
                bookingRepository.findByBookerIdOrderByStartDesc(userId);

        LocalDateTime now = LocalDateTime.now();

        return bookings.stream()
                .filter(booking -> state == BookingState.ALL || (state == BookingState.WAITING
                        && booking.getStatus() == BookingStatus.WAITING)
                        || (state == BookingState.REJECTED
                        && booking.getStatus() == BookingStatus.REJECTED)
                        || (state == BookingState.FUTURE
                        && booking.getStart().isAfter(now))
                        || (state == BookingState.PAST
                        && booking.getEnd().isBefore(now))
                        || (state == BookingState.CURRENT
                        && !booking.getStart().isAfter(now)
                        && !booking.getEnd().isBefore(now)))
                .map(BookingMapper::toDto)
                .toList();
    }

    @Override
    public List<BookingResponseDto> getByOwnerId(Long userId, BookingState state) {
        userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Пользователь с id = " + userId
                        + " не найден"));

        List<Booking> bookings =
                bookingRepository.findByItemOwnerIdOrderByStartDesc(userId);

        LocalDateTime now = LocalDateTime.now();

        return bookings.stream()
                .filter(booking -> state == BookingState.ALL || (state == BookingState.WAITING
                        && booking.getStatus() == BookingStatus.WAITING)
                        || (state == BookingState.REJECTED
                        && booking.getStatus() == BookingStatus.REJECTED)
                        || (state == BookingState.FUTURE
                        && booking.getStart().isAfter(now))
                        || (state == BookingState.PAST
                        && booking.getEnd().isBefore(now))
                        || (state == BookingState.CURRENT
                        && !booking.getStart().isAfter(now)
                        && !booking.getEnd().isBefore(now)))
                .map(BookingMapper::toDto)
                .toList();
    }
}
