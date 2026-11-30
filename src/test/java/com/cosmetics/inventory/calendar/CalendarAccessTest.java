package com.cosmetics.inventory.calendar;

import com.cosmetics.inventory.branch.BranchScope;
import com.cosmetics.inventory.user.UserEntity;
import com.cosmetics.inventory.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest
@Transactional
class CalendarAccessTest {
    @Autowired CalendarRepository entries;

    private CalendarEntry entry(String branch, CalendarEntry.Kind kind, Instant start) {
        CalendarEntry e = new CalendarEntry();
        e.ownerId = -1L;
        e.kind = kind;
        e.title = "Calendar test";
        e.branch = branch;
        e.starts = start;
        e.notifyAt = start;
        if (kind == CalendarEntry.Kind.EVENT) e.ends = start.plusSeconds(7200);
        e.recipients.add(-1L);
        return entries.save(e);
    }

    @Test
    void agendaSeparatesPrivateItemsBranchEventsAndAlertRecipients() {
        Instant now = Instant.now();
        var personal = entry("CAL-TEST-A", CalendarEntry.Kind.REMINDER, now.minusSeconds(86400));
        var event = entry("CAL-TEST-A", CalendarEntry.Kind.EVENT, now.minusSeconds(60));
        var other = entry("CAL-TEST-B", CalendarEntry.Kind.EVENT, now);
        assertThat(entries.visible(-2L, "CAL-TEST-A", now, now.plusSeconds(86400), true))
                .contains(event).doesNotContain(personal, other);
        assertThat(entries.visible(-1L, "CAL-TEST-A", now, now.plusSeconds(86400), true)).contains(personal, event);
        assertThat(entries.due(-2L, "CAL-TEST-A", now)).isEmpty();
        event.recipients.add(-2L);
        assertThat(entries.due(-2L, "CAL-TEST-A", now)).containsExactly(event);
        event.recipients.remove(-2L);
        assertThat(entries.due(-1L, "CAL-TEST-A", now)).contains(event, personal);
    }

    @Test
    void cannotCompleteAnotherPersonsReminderOrCreateBranchEventAsStaff() {
        var users = mock(UserRepository.class);
        var person = mock(UserEntity.class);
        when(person.isActive()).thenReturn(true);
        when(person.getId()).thenReturn(-2L);
        when(users.findByEmailIgnoreCase("staff")).thenReturn(Optional.of(person));
        var auth = new UsernamePasswordAuthenticationToken("staff", null, List.of());
        var controller = new CalendarController(entries, users, mock(BranchScope.class));
        var other = entry("CAL-TEST-A", CalendarEntry.Kind.REMINDER, Instant.now());
        assertThatThrownBy(() -> controller.calendarAction(other.id, CalendarController.Action.DONE, auth))
                .isInstanceOf(AccessDeniedException.class);
        var event = new CalendarController.Input("Stocktake", CalendarEntry.Kind.EVENT, "CAL-TEST-A",
                Instant.now().toString(), null, false, 0, List.of());
        assertThatThrownBy(() -> controller.addCalendarItem(event, auth)).isInstanceOf(AccessDeniedException.class);
    }
}
