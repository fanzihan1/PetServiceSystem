package com.petservice.backend.pet;

import com.petservice.backend.user.User;
import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity @Table(name="pets") @Getter @Setter @NoArgsConstructor
public class Pet {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional=false, fetch=FetchType.LAZY) @JoinColumn(name="owner_id") private User owner;
    @Column(nullable=false) private String name;
    @Column(nullable=false) private String species;
    private String breed; private Integer ageYears; private String weight; private String notes;
    @Column(nullable=false) private Instant createdAt = Instant.now();
}
