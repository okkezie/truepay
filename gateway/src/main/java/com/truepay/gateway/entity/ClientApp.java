package com.truepay.gateway.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Entity
@Table(name = "client_apps")
@Data
@NoArgsConstructor
public class ClientApp extends BaseEntity {

    @Column(nullable = false)
    private String username;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String secret;

    @ElementCollection
    @CollectionTable(name = "client_app_permissions", joinColumns = @JoinColumn(name = "client_app_id"))
    @Column(name = "permission")
    private List<String> permissions;
}