package com.petservice.backend.catalog;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity @Table(name="grooming_services") @Getter @Setter @NoArgsConstructor
public class GroomingService {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false) private String name; private String description;
    @Column(nullable=false) private String category = "日常护理";
    @Column(nullable=false) private String color = "#8bbf9f";
    @Column(nullable=false) private boolean popular;
    @Column(nullable=false) private Integer durationMinutes;
    @Column(nullable=false, precision=10, scale=2) private BigDecimal price;
    @Column(nullable=false) private boolean active = true;
}
