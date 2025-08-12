package com.ssafy.ssokdak.device.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "device")
@Getter @Setter
public class Device {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String serial;

    @Column(nullable = false, length = 128)
    private String secret;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Status status = Status.ACTIVE;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Pattern(regexp="^[AD]$")
    @Column(name = "voice_type", length = 1, nullable = false)
    private String voiceType; // "A" | "D"


    public enum Status { ACTIVE, INACTIVE }
}