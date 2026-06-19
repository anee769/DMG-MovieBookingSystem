package com.dmg.moviebooking.catalog;

import com.dmg.moviebooking.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "city")
@Getter
@Setter
@NoArgsConstructor
public class City extends BaseEntity {

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String state;

    public City(String name, String state) {
        this.name = name;
        this.state = state;
    }
}
