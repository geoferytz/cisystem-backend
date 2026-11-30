package com.cosmetics.inventory.calendar;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface StickyNoteRepository extends JpaRepository<StickyNote, Long> {
    List<StickyNote> findByOwnerIdOrderByIdDesc(Long ownerId);
    Optional<StickyNote> findByIdAndOwnerId(Long id, Long ownerId);
}
