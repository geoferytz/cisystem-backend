package com.cosmetics.inventory.calendar;

import com.cosmetics.inventory.branch.BranchScope;
import com.cosmetics.inventory.user.UserEntity;
import com.cosmetics.inventory.user.UserRepository;
import org.springframework.graphql.data.method.annotation.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
@PreAuthorize("isAuthenticated()")
@Transactional(readOnly = true)
public class CalendarController {
    static final ZoneId ZONE = ZoneId.of("Africa/Dar_es_Salaam");
    private final CalendarRepository entries;
    private final UserRepository users;
    private final BranchScope branches;

    public CalendarController(CalendarRepository entries, UserRepository users, BranchScope branches) {
        this.entries = entries;
        this.users = users;
        this.branches = branches;
    }

    public record Input(String title, CalendarEntry.Kind kind, String branch, String start, String end,
                        boolean allDay, int leadMinutes, List<Long> recipients) {}
    public record Item(Long id, String title, CalendarEntry.Kind kind, String branch, String start, String end,
                       boolean allDay, boolean done, boolean mine) {}
    public record Person(Long id, String name) {}
    public enum Action { DONE, SNOOZE, DISMISS, CANCEL }

    private Long user(Authentication auth) {
        return users.findByEmailIgnoreCase(auth.getName()).filter(UserEntity::isActive)
                .orElseThrow(() -> new AccessDeniedException("Inactive account")).getId();
    }

    private Item dto(CalendarEntry e, Long user) {
        return new Item(e.id, e.title, e.kind, e.branch, e.starts.toString(),
                e.ends == null ? null : e.ends.toString(), e.allDay, e.done, e.ownerId.equals(user));
    }

    @QueryMapping
    public List<Item> calendarItems(@Argument String branch, @Argument String month, Authentication auth) {
        Long user = user(auth);
        LocalDate from = month == null ? LocalDate.now(ZONE) : YearMonth.parse(month).atDay(1);
        return entries.visible(user, branches.scopeFilter(auth, branch), from.atStartOfDay(ZONE).toInstant(),
                from.plusMonths(1).atStartOfDay(ZONE).toInstant(), month == null).stream().map(e -> dto(e, user)).toList();
    }

    @QueryMapping
    public List<Item> calendarAlerts(@Argument String branch, Authentication auth) {
        Long user = user(auth);
        return entries.due(user, branches.scopeFilter(auth, branch), Instant.now()).stream().map(e -> dto(e, user)).toList();
    }

    @QueryMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<Person> calendarInvitees(@Argument String branch, Authentication auth) {
        return users.findByActiveTrueAndBranch_CodeIgnoreCaseOrderByName(branches.resolveLocation(auth, branch))
                .stream().map(u -> new Person(u.getId(), u.getName())).toList();
    }

    @MutationMapping
    @Transactional
    public Item addCalendarItem(@Argument Input input, Authentication auth) {
        Long user = user(auth);
        boolean event = input.kind == CalendarEntry.Kind.EVENT;
        if (event && auth.getAuthorities().stream().noneMatch(a -> "ROLE_ADMIN".equals(a.getAuthority())))
            throw new AccessDeniedException("Only admins can schedule branch events");
        if (input.title.isBlank() || input.title.strip().length() > 160 || !Set.of(0, 15, 1440).contains(input.leadMinutes))
            throw new IllegalArgumentException("Enter a title (1-160 characters) and a valid alert time");
        CalendarEntry e = new CalendarEntry();
        e.branch = branches.resolveLocation(auth, input.branch);
        e.ownerId = user;
        e.kind = input.kind;
        e.title = input.title.strip();
        e.starts = Instant.parse(input.start);
        e.ends = input.end == null ? null : Instant.parse(input.end);
        e.allDay = input.allDay;
        if (event ? e.ends == null || !e.ends.isAfter(e.starts) : e.ends != null || e.allDay)
            throw new IllegalArgumentException("An event must end after its start; reminders have a due time only");
        if (e.allDay && (!e.starts.atZone(ZONE).toLocalTime().equals(LocalTime.MIDNIGHT)
                || !e.ends.atZone(ZONE).toLocalTime().equals(LocalTime.MIDNIGHT)))
            throw new IllegalArgumentException("All-day event boundaries must be midnight in East Africa Time");
        e.notifyAt = e.starts.minusSeconds(input.leadMinutes * 60L);
        if (input.recipients != null && !input.recipients.isEmpty()) {
            if (!event) throw new IllegalArgumentException("Reminders are private");
            var allowed = users.findByActiveTrueAndBranch_CodeIgnoreCaseOrderByName(e.branch)
                    .stream().map(UserEntity::getId).collect(Collectors.toSet());
            if (!allowed.containsAll(input.recipients)) throw new IllegalArgumentException("Select active branch staff only");
            e.recipients.addAll(input.recipients);
        }
        e.recipients.add(user);
        return dto(entries.save(e), user);
    }

    @MutationMapping
    @Transactional
    public boolean calendarAction(@Argument Long id, @Argument Action action, Authentication auth) {
        Long user = user(auth);
        CalendarEntry e = entries.findById(id).orElseThrow(() -> new IllegalArgumentException("Calendar item unavailable"));
        if (action == Action.DISMISS) {
            if (!e.recipients.contains(user) || !e.branch.equals(branches.scopeFilter(auth, e.branch)) ||
                    e.notifyAt.isAfter(Instant.now())) throw new AccessDeniedException("Alert unavailable");
            e.recipients.remove(user);
            return true;
        }
        if (!e.ownerId.equals(user)) throw new AccessDeniedException("Only the creator can change this item");
        branches.assertBranch(auth, e.branch);
        if (action == Action.CANCEL) entries.delete(e);
        else {
            if (e.kind != CalendarEntry.Kind.REMINDER || e.done) throw new IllegalArgumentException("Not an open reminder");
            if (action == Action.DONE) e.done = true;
            else {
                if (e.notifyAt.isAfter(Instant.now())) throw new IllegalArgumentException("Reminder is not due yet");
                e.starts = Instant.now().plusSeconds(15 * 60);
                e.notifyAt = e.starts;
                e.recipients.add(user);
            }
        }
        return true;
    }
}
