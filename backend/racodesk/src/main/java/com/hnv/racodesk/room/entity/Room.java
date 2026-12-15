package com.hnv.racodesk.room.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "rooms")
@Getter
@Setter
@NoArgsConstructor
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(nullable = false)
    private int capacity;

    /** Phòng online (Zoom): bỏ qua kiểm tra trùng phòng và sức chứa. */
    @Column(name = "is_online", nullable = false)
    private boolean online;
}
