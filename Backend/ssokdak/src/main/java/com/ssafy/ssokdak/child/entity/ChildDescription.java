package com.ssafy.ssokdak.child.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "child_description")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChildDescription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long descriptionId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "child_id", nullable = false)
    private Child child;  // 자녀 FK

    @Column(nullable = false, length = 255)
    private String content;  // 성향 내용
}
