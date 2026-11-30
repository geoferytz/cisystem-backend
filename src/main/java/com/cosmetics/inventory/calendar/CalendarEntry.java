package com.cosmetics.inventory.calendar;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "calendar_entries", indexes = @Index(columnList = "branch,starts"))
public class CalendarEntry {
    public enum Kind { REMINDER, EVENT }
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) Long id;
    @Version long version;
    @Column(nullable = false) Long ownerId;
    @Enumerated(EnumType.STRING) @Column(nullable = false) Kind kind;
    @Column(nullable = false) String branch;
    @Column(nullable = false, length = 160) String title;
    @Column(nullable = false) Instant starts;
    Instant ends;
    @Column(nullable = false) Instant notifyAt;
    boolean allDay;
    boolean done;
    @ElementCollection
    @CollectionTable(name = "calendar_alert_recipients", joinColumns = @JoinColumn(name = "entry_id"),
            indexes = @Index(columnList = "user_id"))
    @Column(name = "user_id") Set<Long> recipients = new HashSet<>();
}
