package com.cosmetics.inventory.calendar;

import com.cosmetics.inventory.user.UserEntity;
import com.cosmetics.inventory.user.UserRepository;
import org.springframework.graphql.data.method.annotation.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Controller
@PreAuthorize("isAuthenticated()")
@Transactional(readOnly = true)
public class StickyNoteController {
    private final StickyNoteRepository notes;
    private final UserRepository users;

    public StickyNoteController(StickyNoteRepository notes, UserRepository users) {
        this.notes = notes;
        this.users = users;
    }

    public record Item(Long id, StickyNote.Kind kind, String text, boolean done) {
        Item(StickyNote n) { this(n.id, n.kind, n.text, n.done); }
    }

    private Long owner(Authentication auth) {
        return users.findByEmailIgnoreCase(auth.getName()).filter(UserEntity::isActive)
                .orElseThrow(() -> new AccessDeniedException("Inactive account")).getId();
    }

    private StickyNote owned(Long id, Authentication auth) {
        return notes.findByIdAndOwnerId(id, owner(auth))
                .orElseThrow(() -> new IllegalArgumentException("Note unavailable"));
    }

    private String content(String raw) {
        String text = raw.strip();
        if (text.isEmpty() || text.length() > 4000)
            throw new IllegalArgumentException("Enter between 1 and 4000 characters");
        return text;
    }

    @QueryMapping
    public List<Item> myStickyNotes(Authentication auth) {
        return notes.findByOwnerIdOrderByIdDesc(owner(auth)).stream().map(Item::new).toList();
    }

    @MutationMapping @Transactional
    public Item addStickyNote(@Argument StickyNote.Kind kind, @Argument String text, Authentication auth) {
        StickyNote n = new StickyNote();
        n.ownerId = owner(auth);
        n.kind = kind;
        n.text = content(text);
        return new Item(notes.save(n));
    }

    @MutationMapping @Transactional
    public Item editStickyNote(@Argument Long id, @Argument String text, Authentication auth) {
        StickyNote n = owned(id, auth);
        n.text = content(text);
        return new Item(n);
    }

    @MutationMapping @Transactional
    public Item setStickyTaskDone(@Argument Long id, @Argument boolean done, Authentication auth) {
        StickyNote n = owned(id, auth);
        if (n.kind != StickyNote.Kind.TODO) throw new IllegalArgumentException("Only to-dos can be checked off");
        n.done = done;
        return new Item(n);
    }

    @MutationMapping @Transactional
    public boolean deleteStickyNote(@Argument Long id, Authentication auth) {
        notes.delete(owned(id, auth));
        return true;
    }
}
