package ru.practicum.shareit.item;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.item.dto.ItemDto;

import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ItemController.class)
class ItemControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ItemClient itemClient;

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"description\":\"Описание\",\"available\":true}",
            "{\"name\":\"   \",\"description\":\"Описание\",\"available\":true}",
            "{\"name\":\"Дрель\",\"available\":true}",
            "{\"name\":\"Дрель\",\"description\":\"   \",\"available\":true}",
            "{\"name\":\"Дрель\",\"description\":\"Описание\"}"
    })
    void shouldRejectInvalidItemOnCreate(String body) throws Exception {
        mockMvc.perform(post("/items")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemClient);
    }

    @Test
    void shouldAllowCreatingUnavailableItemWithoutRequest() throws Exception {
        when(itemClient.create(eq(1L), any(ItemDto.class)))
                .thenReturn(ResponseEntity.ok(Map.of(
                        "id", 2,
                        "available", false)));

        mockMvc.perform(post("/items")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Дрель\",\"description\":\"Описание\","
                                + "\"available\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));

        verify(itemClient).create(eq(1L), argThat(dto ->
                "Дрель".equals(dto.getName())
                        && Boolean.FALSE.equals(dto.getAvailable())
                        && dto.getRequestId() == null));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"name\":\"   \"}",
            "{\"description\":\"   \"}"
    })
    void shouldRejectBlankFieldsOnUpdate(String body) throws Exception {
        mockMvc.perform(patch("/items/2")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemClient);
    }

    @Test
    void shouldAllowUpdatingOnlyAvailability() throws Exception {
        when(itemClient.update(eq(1L), eq(2L), any(ItemDto.class)))
                .thenReturn(ResponseEntity.ok(Map.of(
                        "id", 2,
                        "available", false)));

        mockMvc.perform(patch("/items/2")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"available\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));

        verify(itemClient).update(eq(1L), eq(2L), argThat(dto ->
                Boolean.FALSE.equals(dto.getAvailable())
                        && dto.getName() == null
                        && dto.getDescription() == null));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{\"text\":\"\"}",
            "{\"text\":\"   \"}"
    })
    void shouldRejectBlankComment(String body) throws Exception {
        mockMvc.perform(post("/items/2/comment")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemClient);
    }

    @Test
    void shouldRejectCreationWithoutUserHeader() throws Exception {
        mockMvc.perform(post("/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Дрель\",\"description\":\"Описание\","
                                + "\"available\":true}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemClient);
    }
}