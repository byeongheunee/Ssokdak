package com.ssafy.ssokdak.child.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "detect_word")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DetectWord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long detectWordId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "child_id", nullable = false)
    private Child child;

    @Column(nullable = false, length = 50)
    private String word;
}
