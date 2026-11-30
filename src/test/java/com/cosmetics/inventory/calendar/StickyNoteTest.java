package com.cosmetics.inventory.calendar;

import com.cosmetics.inventory.user.UserEntity;
import com.cosmetics.inventory.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest
@Transactional
class StickyNoteTest {
    @Autowired StickyNoteRepository notes;

    @Test
    void privateTasksCanBeEditedCompletedAndReopenedOnlyByTheirOwner() {
        UserRepository users = mock(UserRepository.class);
        for (long id : new long[]{-5L, -6L}) {
            UserEntity u = mock(UserEntity.class);
            when(u.getId()).thenReturn(id);
            when(u.isActive()).thenReturn(true);
            when(users.findByEmailIgnoreCase("user" + id)).thenReturn(Optional.of(u));
        }
        var api = new StickyNoteController(notes, users);
        var owner = new UsernamePasswordAuthenticationToken("user-5", null);
        var other = new UsernamePasswordAuthenticationToken("user-6", null);
        var id = api.addStickyNote(StickyNote.Kind.TODO, " Call supplier ", owner).id();
        assertThat(api.myStickyNotes(other)).isEmpty();
        assertThatThrownBy(() -> api.editStickyNote(id, "changed", other)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> api.setStickyTaskDone(id, true, other)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> api.deleteStickyNote(id, other)).isInstanceOf(IllegalArgumentException.class);
        assertThat(api.myStickyNotes(owner).getFirst().text()).isEqualTo("Call supplier");
        api.editStickyNote(id, "Check delivery", owner);
        api.setStickyTaskDone(id, true, owner);
        assertThat(api.myStickyNotes(owner).getFirst()).isEqualTo(
                new StickyNoteController.Item(id, StickyNote.Kind.TODO, "Check delivery", true));
        assertThat(api.setStickyTaskDone(id, false, owner).done()).isFalse();
        api.deleteStickyNote(id, owner);
        assertThat(api.myStickyNotes(owner)).isEmpty();
        var note = api.addStickyNote(StickyNote.Kind.NOTE, "Shelf layout", owner);
        assertThatThrownBy(() -> api.setStickyTaskDone(note.id(), true, owner)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> api.editStickyNote(note.id(), "  ", owner)).isInstanceOf(IllegalArgumentException.class);
    }
}
