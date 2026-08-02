package com.example.app.domain;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "admin_user")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, length = 100)
    private String username;

    @Column(length = 200)
    private String password;

    @Column(length = 30)
    private String role;

    @Builder.Default
    @Column(nullable = false)
    private Boolean active = true;
}
