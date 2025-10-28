package com.sprightly.ingest.factory;

import com.sprightly.ingest.mapper.DataMapper;
import com.sprightly.ingest.mapper.SensorDataMapper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class DataMapperFactory {
    
    @Inject
    SensorDataMapper sensorDataMapper;
    
    public DataMapper createMapper(String deviceTypeId) {
        return switch (deviceTypeId.toLowerCase()) {
            case "sensor", "temperature_sensor", "humidity_sensor", "pressure_sensor" -> 
                sensorDataMapper;
            
            default -> throw new IllegalArgumentException(
                "Unknown device type: " + deviceTypeId + 
                ". Supported types: sensor, temperature_sensor, humidity_sensor"
            );
        };
    }
}