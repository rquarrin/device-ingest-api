package com.sprightly.ingest.mapper;

import com.sprightly.ingest.entity.DeviceRecordEntity;
import com.sprightly.ingest.fb.DeviceDataFormat;
import com.sprightly.ingest.fb.DeviceRecord;
import com.sprightly.ingest.fb.KeyValue;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;

@ApplicationScoped
public class SensorDataMapper implements DataMapper {
    
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    @Override
    @Transactional
    public void writeRecord(String deviceId, byte[] record, DeviceDataFormat deviceDataFormat) {
        try {
            // Parse FlatBuffers data
            ByteBuffer buffer = ByteBuffer.wrap(record);
            DeviceRecord deviceRecord = DeviceRecord.getRootAsDeviceRecord(buffer);
            
            Log.debugf("Parsing record for device %s with %d fields", 
                       deviceId, deviceRecord.dataLength());
            
            // Convert FlatBuffers data to Map
            Map<String, String> dataMap = new HashMap<>();
            for (int i = 0; i < deviceRecord.dataLength(); i++) {
                KeyValue kv = deviceRecord.data(i);
                dataMap.put(kv.key(), kv.value());
            }
            
            validateRecord(dataMap, deviceDataFormat);
            
            DeviceRecordEntity entity = new DeviceRecordEntity();
            entity.deviceId = deviceId;
            entity.timestamp = deviceRecord.timestamp();
            entity.deviceTypeId = deviceDataFormat.deviceTypeId();
            entity.data = objectMapper.writeValueAsString(dataMap);
            
            entity.persist();
            
            Log.infof("Successfully persisted record for device: %s", deviceId);
            
        } catch (Exception e) {
            Log.errorf("Failed to process record for device %s: %s", deviceId, e.getMessage());
            throw new RuntimeException("Failed to process record", e);
        }
    }
    
    private void validateRecord(Map<String, String> dataMap, DeviceDataFormat format) {
        for (int i = 0; i < format.fieldsLength(); i++) {
            var fieldDef = format.fields(i);
            if (fieldDef.required() && !dataMap.containsKey(fieldDef.name())) {
                throw new IllegalArgumentException(
                    String.format("Missing required field: %s", fieldDef.name())
                );
            }
        }
    }
}