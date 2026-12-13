package ru.practicum.shareit.item;

import org.springframework.stereotype.Repository;
import ru.practicum.shareit.item.model.Item;

import java.util.*;

@Repository
public class InMemoryItemRepository implements ItemRepository {

    private final Map<Long, Item> items = new HashMap<>();
    private long nextId = 1;

    @Override
    public Item save(Item item) {
        item.setId(nextId);
        items.put(item.getId(), item);
        nextId++;
        return item;
    }

    @Override
    public Optional<Item> findById(Long itemId) {
        return Optional.ofNullable(items.get(itemId));
    }

    @Override
    public List<Item> findByOwnerId(Long userId) {
        List<Item> result = new ArrayList<>();

        for (Item item : items.values()) {
            if (item.getOwner().getId().equals(userId)) {
                result.add(item);
            }
        }
        return result;
    }

    @Override
    public List<Item> search(String text) {
        List<Item> result = new ArrayList<>();

        if (text == null || text.isBlank()) {
            return result;
        }

        String searchText = text.toLowerCase(Locale.ROOT);

        for (Item item : items.values()) {
            if (Boolean.TRUE.equals(item.getAvailable())) {
                boolean nameMatches = item.getName()
                        .toLowerCase(Locale.ROOT)
                        .contains(searchText);

                boolean descriptionMatches = item.getDescription()
                        .toLowerCase(Locale.ROOT)
                        .contains(searchText);

                if (nameMatches || descriptionMatches) {
                    result.add(item);
                }
            }
        }

        return result;
    }
}
