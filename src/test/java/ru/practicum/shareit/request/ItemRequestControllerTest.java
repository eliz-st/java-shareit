package ru.practicum.shareit.request;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.request.dto.ItemRequestResponseDto;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

@WebMvcTest(ItemRequestController.class)
public class ItemRequestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ItemRequestService itemRequestService;

    @Test
    void shouldCreateRequest() throws Exception {

        ItemRequestResponseDto response = new ItemRequestResponseDto();

        response.setId(1L);
        response.setDescription("Нужна дрель");
        response.setCreated(LocalDateTime.of(2026, 12, 19, 10, 0));

        when(itemRequestService.create(eq(1L), any(ItemRequestDto.class)))
                .thenReturn(response);

        mockMvc.perform(post("/requests")
                .header("X-Sharer-User-Id", 1L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                        """
                                {"description": "Нужна дрель"}
                                """
                ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.description").value("Нужна дрель"));
    }

    @Test
    void shouldRejectBlankDescription() throws Exception {

        mockMvc.perform(post("/requests")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                        {"description": " "}
                                        """
                        ))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemRequestService);
    }

    @Test
    void shouldReturnOwnRequests() throws Exception {

        ItemRequestResponseDto response = new ItemRequestResponseDto();

        response.setId(1L);
        response.setDescription("Нужна дрель");

        when(itemRequestService.getOwnRequests(1L))
                .thenReturn(List.of(response));

        mockMvc.perform(get("/requests")
                .header("X-Sharer-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void shouldReturnOtherRequests() throws Exception {

        ItemRequestResponseDto response = new ItemRequestResponseDto();

        response.setId(1L);
        response.setDescription("Нужна дрель");

        when(itemRequestService.getOtherRequests(1L))
                .thenReturn(List.of(response));

        mockMvc.perform(get("/requests/all")
                        .header("X-Sharer-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void shouldReturnRequestById() throws Exception {

        ItemRequestResponseDto response = new ItemRequestResponseDto();

        response.setId(2L);
        response.setDescription("Нужна дрель");

        when(itemRequestService.getById(1L, 2L))
                .thenReturn(response);

        mockMvc.perform(get("/requests/2")
                        .header("X-Sharer-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2));
    }

}
