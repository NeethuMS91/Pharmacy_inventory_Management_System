package com.Pharmacy.Carepulse.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.util.List;

@Entity
@Table(name = "storage_locations")
public class StorageLocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Rack is required")
    @Column(nullable = false)
    private String rack;

    @NotBlank(message = "Shelf is required")
    @Column(nullable = false)
    private String shelf;

    @NotNull(message = "Capacity is required")
    @Min(value = 1, message = "Capacity must be at least 1")
    @Column(nullable = false)
    private Integer capacity;

    @Column(nullable = false)
    private Integer occupied = 0;

    @OneToMany(mappedBy = "storageLocation")
    @com.fasterxml.jackson.annotation.JsonIgnore
    private List<Medicine> medicines;

    public StorageLocation() {
    }

    public StorageLocation(String rack, String shelf, Integer capacity) {
        this.rack = rack;
        this.shelf = shelf;
        this.capacity = capacity;
        this.occupied = 0;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getRack() {
        return rack;
    }

    public void setRack(String rack) {
        this.rack = rack;
    }

    public String getShelf() {
        return shelf;
    }

    public void setShelf(String shelf) {
        this.shelf = shelf;
    }

    public Integer getCapacity() {
        return capacity;
    }

    public void setCapacity(Integer capacity) {
        this.capacity = capacity;
    }

    public Integer getOccupied() {
        return occupied;
    }

    public void setOccupied(Integer occupied) {
        this.occupied = occupied;
    }

    public List<Medicine> getMedicines() {
        return medicines;
    }

    public void setMedicines(List<Medicine> medicines) {
        this.medicines = medicines;
    }

    public Integer getAvailable() {
        int diff = capacity - occupied;
        return diff < 0 ? 0 : diff;
    }
}
