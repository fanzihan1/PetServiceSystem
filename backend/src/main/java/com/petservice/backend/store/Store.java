package com.petservice.backend.store;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity
@Table(name = "stores")
@Getter
@Setter
@NoArgsConstructor
public class Store {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 120)
    private String name;

    @Column(nullable = false, length = 255)
    private String address;

    @Column(length = 30)
    private String phone;

    @Column(length = 30)
    private String distance;

    @Column(precision = 2, scale = 1)
    private BigDecimal rating;

    @Column(length = 50)
    private String slots;

    @Column(name = "business_hours", nullable = false, length = 40)
    private String businessHours = "09:00-19:00";

    @Column(nullable = false)
    private Integer capacity = 3;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "manager_name", length = 80)
    private String managerName;

    @Column(length = 500)
    private String description;
}
