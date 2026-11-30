package com.cosmetics.inventory.calendar;

import jakarta.persistence.*;

@Entity
@Table(name = "calendar_sticky_notes", indexes = @Index(columnList = "owner_id,id"))
public class StickyNote {
    public enum Kind { NOTE, TODO }
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) Long id;
    @Version long version;
    @Column(name = "owner_id", nullable = false) Long ownerId;
    @Enumerated(EnumType.STRING) @Column(nullable = false) Kind kind;
    @Column(nullable = false, length = 4000) String text;
    @Column(nullable = false) boolean done;
}
