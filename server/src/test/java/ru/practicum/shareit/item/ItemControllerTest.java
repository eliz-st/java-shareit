package ru.practicum.shareit.item;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.CommentResponseDto;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.dto.ItemResponseDto;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ItemController.class)
class ItemControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ItemService itemService;

    @Test
    void shouldCreateItem() throws Exception {
        when(itemService.create(eq(1L), any(ItemDto.class)))
                .thenReturn(itemDto());

        mockMvc.perform(post("/items")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Дрель\",\"description\":\"Ударная дрель\","
                                + "\"available\":true,\"requestId\":3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.name").value("Дрель"))
                .andExpect(jsonPath("$.requestId").value(3));

        verify(itemService).create(eq(1L), any(ItemDto.class));
    }

    @Test
    void shouldReturnItemById() throws Exception {
        when(itemService.getById(1L, 2L)).thenReturn(itemResponseDto());

        mockMvc.perform(get("/items/2")
                        .header("X-Sharer-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.name").value("Дрель"))
                .andExpect(jsonPath("$.comments").isArray());

        verify(itemService).getById(1L, 2L);
    }

    @Test
    void shouldReturnOwnerItems() throws Exception {
        when(itemService.getByOwnerId(1L))
                .thenReturn(List.of(itemResponseDto()));

        mockMvc.perform(get("/items")
                        .header("X-Sharer-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(2));

        verify(itemService).getByOwnerId(1L);
    }

    @Test
    void shouldUpdateItem() throws Exception {
        ItemDto response = itemDto();
        response.setAvailable(false);

        when(itemService.update(eq(1L), eq(2L), any(ItemDto.class)))
                .thenReturn(response);

        mockMvc.perform(patch("/items/2")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"available\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.available").value(false));

        verify(itemService).update(eq(1L), eq(2L), any(ItemDto.class));
    }

    @Test
    void shouldSearchItems() throws Exception {
        when(itemService.search("дрель")).thenReturn(List.of(itemDto()));

        mockMvc.perform(get("/items/search")
                        .param("text", "дрель"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Дрель"));

        verify(itemService).search("дрель");
    }

    @Test
    void shouldAddComment() throws Exception {
        CommentResponseDto response = new CommentResponseDto();
        response.setId(5L);
        response.setText("Хорошая дрель");
        response.setAuthorName("Лиза");
        response.setCreated(LocalDateTime.of(2026, 12, 19, 10, 0));

        when(itemService.addComment(eq(1L), eq(2L), any(CommentDto.class)))
                .thenReturn(response);

        mockMvc.perform(post("/items/2/comment")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Хорошая дрель\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.text").value("Хорошая дрель"))
                .andExpect(jsonPath("$.authorName").value("Лиза"));

        verify(itemService).addComment(eq(1L), eq(2L), any(CommentDto.class));
    }

    private ItemDto itemDto() {
        ItemDto dto = new ItemDto();
        dto.setId(2L);
        dto.setName("Дрель");
        dto.setDescription("Ударная дрель");
        dto.setAvailable(true);
        dto.setRequestId(3L);
        return dto;
    }

    private ItemResponseDto itemResponseDto() {
        ItemResponseDto dto = new ItemResponseDto();
        dto.setId(2L);
        dto.setName("Дрель");
        dto.setDescription("Ударная дрель");
        dto.setAvailable(true);
        dto.setComments(List.of());
        return dto;
    }
}