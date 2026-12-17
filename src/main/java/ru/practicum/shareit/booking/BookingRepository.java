package ru.practicum.shareit.booking;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByBookerIdOrderByStartDesc(Long userId);

    List<Booking> findByItemOwnerIdOrderByStartDesc(Long ownerId);

    List<Booking> findByItemIdAndStatusOrderByStartDesc(Long itemId, BookingStatus status);

    boolean existsByItemIdAndBookerIdAndStatusAndEndBefore(Long itemId, Long bookerId, BookingStatus status,
            LocalDateTime end);

    List<Booking> findByBookerIdAndStartAfterOrderByStartDesc(Long bookerId, LocalDateTime now);

    List<Booking> findByBookerIdAndEndBeforeOrderByStartDesc(Long bookerId, LocalDateTime now);

    List<Booking> findByBookerIdAndStatusOrderByStartDesc(Long bookerId, BookingStatus status);

    @Query("""
        select b from Booking b
        where b.booker.id = :userId
          and b.start <= :now
          and b.end >= :now
        order by b.start desc
        """)
    List<Booking> findCurrentByBookerId(
            @Param("userId") Long userId,
            @Param("now") LocalDateTime now);

    List<Booking> findByItemOwnerIdAndStartAfterOrderByStartDesc(
            Long ownerId, LocalDateTime now);

    List<Booking> findByItemOwnerIdAndEndBeforeOrderByStartDesc(
            Long ownerId, LocalDateTime now);

    List<Booking> findByItemOwnerIdAndStatusOrderByStartDesc(
            Long ownerId, BookingStatus status);

    @Query("""
        select b from Booking b
        where b.item.owner.id = :userId
          and b.start <= :now
          and b.end >= :now
        order by b.start desc
        """)
    List<Booking> findCurrentByOwnerId(
            @Param("userId") Long userId,
            @Param("now") LocalDateTime now);

    List<Booking> findByItemIdInAndStatusOrderByStartDesc(
            List<Long> itemIds, BookingStatus status);
}
