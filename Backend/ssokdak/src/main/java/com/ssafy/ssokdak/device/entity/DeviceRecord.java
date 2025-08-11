package com.ssafy.ssokdak.device.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "device_record")
@Getter @Setter
public class DeviceRecord {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 64)
    private String serial;

    @Column(name = "file_path", nullable = false, length = 512)
    private String filePath;

    @Column(name = "duration_ms")
    private Integer durationMs;

    @Column(name = "recorded_at")
    private LocalDateTime recordedAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}