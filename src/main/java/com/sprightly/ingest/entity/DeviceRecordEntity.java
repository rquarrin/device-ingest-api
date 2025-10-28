package com.sprightly.ingest.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "device_records", indexes = {
    @Index(name = "idx_device_timestamp", columnList = "device_id,timestamp"),
    @Index(name = "idx_device_type", columnList = "device_type_id")
})
public class DeviceRecordEntity extends PanacheEntityBase {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    
    @Column(name = "device_id", nullable = false, length = 100)
    public String deviceId;
    
    @Column(name = "device_type_id", nullable = false, length = 50)
    public String deviceTypeId;
    
    @Column(nullable = false)
    public Long timestamp;
    
    @Column(name = "created_at", nullable = false)
    public Instant createdAt;
    
    @Column(columnDefinition = "text", nullable = false)
    public String data;
    
    @PrePersist
    public void prePersist() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }
}