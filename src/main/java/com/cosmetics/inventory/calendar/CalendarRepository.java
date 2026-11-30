package com.cosmetics.inventory.calendar;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.time.Instant;
import java.util.List;

public interface CalendarRepository extends JpaRepository<CalendarEntry, Long> {
    @Query("""
        select e from CalendarEntry e where (e.ownerId = :user or e.kind = EVENT)
        and (:branch is null or e.branch = :branch) and e.starts < :until
        and (e.starts >= :since or e.ends > :since or
             (:agenda = true and e.kind = REMINDER and e.done = false))
        order by e.starts, e.id
        """)
    List<CalendarEntry> visible(Long user, String branch, Instant since, Instant until, boolean agenda);

    @Query("""
        select e from CalendarEntry e join e.recipients r where r = :user and e.done = false
        and e.notifyAt <= :now and (:branch is null or e.branch = :branch) order by e.notifyAt, e.id
        """)
    List<CalendarEntry> due(Long user, String branch, Instant now);
}
