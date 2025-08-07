package com.ssafy.ssokdak.child.entity;

import com.ssafy.ssokdak.login.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "child")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Child {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long childId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 50)
    private String childName;

    private LocalDate birth;

    @Column(columnDefinition = "ENUM('M','F')")
    private String gender;

    @CreationTimestamp
    private LocalDateTime createdAt;

    @Column(length = 100)
    private String deviceSerialNumber;

    @Column(length = 50)
    private String wakeWord;

    @Column(columnDefinition = "ENUM('ON','OFF','DISCONNECTED')")
    private String deviceStatus;

    @Column(length = 20)
    private String firmwareVersion;

    @Column(length = 255)
    private String profileImagePath;

    public void updateProfileImagePath(String path) {
        this.profileImagePath = path;
    }

}
