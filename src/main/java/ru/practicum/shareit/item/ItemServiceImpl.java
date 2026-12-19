package ru.practicum.shareit.item;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.practicum.shareit.booking.Booking;
import ru.practicum.shareit.booking.BookingMapper;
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
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ItemServiceImpl implements ItemService {

    private final ItemRepository itemRepository;
    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;
    private final CommentRepository commentRepository;
    private final ItemRequestRepository itemRequestRepository;

    public ItemServiceImpl(ItemRepository itemRepository, UserRepository userRepository,
                           BookingRepository bookingRepository, CommentRepository commentRepository,
                           ItemRequestRepository itemRequestRepository) {
        this.itemRepository = itemRepository;
        this.userRepository = userRepository;
        this.bookingRepository = bookingRepository;
        this.commentRepository = commentRepository;
        this.itemRequestRepository = itemRequestRepository;
    }

    @Override
    @Transactional
    public ItemDto create(Long userId, ItemDto itemDto) {
        User owner = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Пользователь с id = " + userId + " не найден"));

        Item item = ItemMapper.toModel(itemDto);
        item.setOwner(owner);

        if (itemDto.getRequestId() != null) {
            ItemRequest itemRequest = itemRequestRepository.findById(itemDto.getRequestId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "Запрос с id = " + itemDto.getRequestId() + " не найден"));

            item.setRequest(itemRequest);
        }

        Item savedItem = itemRepository.save(item);
        return ItemMapper.toDto(savedItem);
    }

    @Override
    public ItemResponseDto getById(Long userId, Long itemId) {
        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Вещь с id = " + itemId + " не найдена"));

        if (item.getOwner().getId().equals(userId)) {
            return toResponseDto(item);
        }

        ItemResponseDto dto = ItemMapper.toResponseDto(item);
        dto.setComments(getComments(itemId));
        return dto;
    }

    @Override
    public List<ItemResponseDto> getByOwnerId(Long userId) {
        userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Пользователь с id = " + userId + " не найден"));

        List<Item> items = itemRepository.findByOwnerId(userId);

        List<Long> itemIds = items.stream()
                .map(Item::getId)
                .toList();

        List<Booking> bookings =
                bookingRepository.findByItemIdInAndStatusOrderByStartDesc(
                        itemIds, BookingStatus.APPROVED);

        List<Comment> comments =
                commentRepository.findByItemIdInOrderByCreatedDesc(itemIds);

        Map<Long, List<Booking>> bookingsByItemId = bookings.stream()
                .collect(Collectors.groupingBy(
                        booking -> booking.getItem().getId()));

        Map<Long, List<Comment>> commentsByItemId = comments.stream()
                .collect(Collectors.groupingBy(
                        comment -> comment.getItem().getId()));

        LocalDateTime now = LocalDateTime.now();

        return items.stream()
                .map(item -> toResponseDto(
                        item,
                        bookingsByItemId.getOrDefault(item.getId(), List.of()),
                        commentsByItemId.getOrDefault(item.getId(), List.of()),
                        now))
                .toList();
    }

    private ItemResponseDto toResponseDto(
            Item item,
            List<Booking> bookings,
            List<Comment> comments,
            LocalDateTime now) {

        ItemResponseDto dto = ItemMapper.toResponseDto(item);

        bookings.stream()
                .filter(booking -> !booking.getStart().isAfter(now))
                .findFirst()
                .ifPresent(booking ->
                        dto.setLastBooking(BookingMapper.toShortDto(booking)));

        bookings.stream()
                .filter(booking -> booking.getStart().isAfter(now))
                .min(Comparator.comparing(Booking::getStart))
                .ifPresent(booking ->
                        dto.setNextBooking(BookingMapper.toShortDto(booking)));

        dto.setComments(comments.stream()
                .map(CommentMapper::toDto)
                .toList());

        return dto;
    }

    @Override
    @Transactional
    public ItemDto update(Long userId, Long itemId, ItemDto itemDto) {
        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Вещь с id = " + itemId + " не найдена"));

        if (!item.getOwner().getId().equals(userId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Вещь с id = " + itemId
                            + " не принадлежит пользователю с id = " + userId);
        }

        if (itemDto.getName() != null && itemDto.getName().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Название не должно быть пустым");
        }

        if (itemDto.getDescription() != null && itemDto.getDescription().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Описание не должно быть пустым");
        }

        if (itemDto.getName() != null) {
            item.setName(itemDto.getName());
        }

        if (itemDto.getDescription() != null) {
            item.setDescription(itemDto.getDescription());
        }

        if (itemDto.getAvailable() != null) {
            item.setAvailable(itemDto.getAvailable());
        }

        return ItemMapper.toDto(item);
    }

    @Override
    public List<ItemDto> search(String text) {

        if (text == null || text.isBlank()) {
            return List.of();
        }

        return itemRepository.search(text)
                .stream()
                .map(ItemMapper::toDto)
                .toList();
    }

    private ItemResponseDto toResponseDto(Item item) {
        ItemResponseDto dto = ItemMapper.toResponseDto(item);

        List<Booking> bookings =
                bookingRepository.findByItemIdAndStatusOrderByStartDesc(
                        item.getId(), BookingStatus.APPROVED);

        LocalDateTime now = LocalDateTime.now();

        bookings.stream()
                .filter(booking -> !booking.getStart().isAfter(now))
                .findFirst()
                .ifPresent(booking ->
                        dto.setLastBooking(BookingMapper.toShortDto(booking)));

        bookings.stream()
                .filter(booking -> booking.getStart().isAfter(now))
                .min(Comparator.comparing(Booking::getStart))
                .ifPresent(booking ->
                        dto.setNextBooking(BookingMapper.toShortDto(booking)));

        dto.setComments(getComments(item.getId()));

        return dto;
    }

    @Override
    @Transactional
    public CommentResponseDto addComment(
            Long userId, Long itemId, CommentDto commentDto) {
        User author = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Пользователь с id = " + userId + " не найден"));

        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Вещь с id = " + itemId + " не найдена"));

        boolean hasCompletedBooking =
                bookingRepository.existsByItemIdAndBookerIdAndStatusAndEndBefore(
                        itemId, userId, BookingStatus.APPROVED, LocalDateTime.now());

        if (!hasCompletedBooking) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Отзыв можно оставить только после завершённой аренды");
        }

        Comment comment = CommentMapper.toModel(commentDto, item, author);

        Comment savedComment = commentRepository.save(comment);
        return CommentMapper.toDto(savedComment);
    }

    private List<CommentResponseDto> getComments(Long itemId) {
        return commentRepository.findByItemIdOrderByCreatedDesc(itemId)
                .stream()
                .map(CommentMapper::toDto)
                .toList();
    }
}
