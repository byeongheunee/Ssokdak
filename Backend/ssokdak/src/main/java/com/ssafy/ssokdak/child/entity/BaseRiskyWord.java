package com.ssafy.ssokdak.child.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BaseRiskyWord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long riskyWordId;

    @Column(nullable = false, unique = true, length = 100)
    private String word;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private RiskType type;

    public enum RiskType {
        우울, 폭력, 욕설, 기타
    }
}
