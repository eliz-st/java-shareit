package ru.practicum.shareit.request;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.practicum.shareit.item.ItemRepository;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.request.dto.ItemRequestResponseDto;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserRepository;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ItemRequestServiceImpl implements ItemRequestService {

    private final ItemRequestRepository itemRequestRepository;
    private final UserRepository userRepository;
    private final ItemRepository itemRepository;

    public ItemRequestServiceImpl(ItemRequestRepository itemRequestRepository,
                                  UserRepository userRepository, ItemRepository itemRepository) {
        this.itemRequestRepository = itemRequestRepository;
        this.userRepository = userRepository;
        this.itemRepository = itemRepository;
    }

    @Override
    @Transactional
    public ItemRequestResponseDto create(Long userId, ItemRequestDto dto) {
        User requestor = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Пользователь с id = " + userId
                + " не найден"));

        ItemRequest savedRequest = itemRequestRepository.save(ItemRequestMapper.toModel(dto, requestor));
        return ItemRequestMapper.toDto(savedRequest);
    }

    @Override
    public List<ItemRequestResponseDto> getOwnRequests(Long userId) {
    userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Пользователь с id = " + userId
                        + " не найден"));

        List<ItemRequest> requests = itemRequestRepository.findByRequestorIdOrderByCreatedDesc(userId);
        return toResponseDtos(requests);
    }

    @Override
    public ItemRequestResponseDto getById(Long userId, Long requestId) {
        userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Пользователь с id = " + userId
                        + " не найден"));

        ItemRequest request = itemRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Запрос с id = " + requestId
                + " не найден"));

        ItemRequestResponseDto dto = ItemRequestMapper.toDto(request);
        List<Item> items = itemRepository.findByRequestId(requestId);
        dto.setItems(items.stream()
                .map(ItemRequestMapper::toItemDto)
                .toList());

        return dto;
    }

    @Override
    public List<ItemRequestResponseDto> getOtherRequests(Long userId) {
        userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Пользователь с id = " + userId
                        + " не найден"));

        List<ItemRequest> otherRequests = itemRequestRepository.findByRequestorIdNotOrderByCreatedDesc(userId);
        return toResponseDtos(otherRequests);
    }

    private List<ItemRequestResponseDto> toResponseDtos(List<ItemRequest> requests) {
        List<Long> requestIds = requests.stream()
                .map(ItemRequest::getId)
                .toList();

        List<Item> items = itemRepository.findByRequestIdIn(requestIds);

        Map<Long, List<Item>> itemByRequestId = items.stream()
                .collect(Collectors.groupingBy(item -> item.getRequest().getId()));

        return requests.stream()
                .map(request -> {
                    ItemRequestResponseDto dto = ItemRequestMapper.toDto(request);

                    List<Item> requestItems = itemByRequestId.getOrDefault(request.getId(), List.of());

                    dto.setItems(requestItems.stream()
                            .map(ItemRequestMapper::toItemDto)
                            .toList());

                    return dto;
                })
                .toList();
    }
}
