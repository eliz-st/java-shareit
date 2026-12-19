package ru.practicum.shareit.request;

import java.util.List;

public interface ItemRequestService {

    ItemRequestResponseDto create(Long userId, ItemRequestDto dto);

    List<ItemRequestResponseDto> getOwnRequests(Long userId);

    ItemRequestResponseDto getById(Long userId, Long requestId);

    List<ItemRequestResponseDto> getOtherRequests(Long userId);

}