package com.ssafy.ssokdak.child.entity;


import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Conversation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long conversationId;

    @Column(nullable = false)
    private Long childId;

    @Lob
    @Column(nullable = false)
    private String conversationText;

    @Column
    private Long durationSeconds;

    @Lob
    @Column(nullable = false)
    private String reportText;

    @Column(nullable = false)
    private Float joyScore;

    @Column(nullable = false)
    private Float sadnessScore;

    @Column(nullable = false)
    private Float angerScore;

    @Column(nullable = false)
    private Float fearScore;

    @Column(nullable = false)
    private Float surpriseScore;

    @Column(nullable = false)
    private Float neutralScore;

    @Column(nullable = false)
    private LocalDate date; // 예: 2025-08-08
}
