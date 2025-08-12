package com.ssafy.ssokdak.child.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AudioClip {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long audioClipId;

    @Column(columnDefinition = "TEXT")
    private String segmentText;

    private String detectedWord;
    private String emotion;

    @Column(nullable = false)
    private String audioPath;

    private Float startTime;
    private Float endTime;

    @Column(name = "child_id")
    private Long childId;

    private LocalDateTime createdAt;
    private String serial;                  // 업로드 기기
}
