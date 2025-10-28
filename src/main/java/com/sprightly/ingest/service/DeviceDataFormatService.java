package com.sprightly.ingest.service;

import com.google.flatbuffers.FlatBufferBuilder;
import com.sprightly.ingest.fb.DeviceDataFormat;
import com.sprightly.ingest.fb.FieldDefinition;
import io.quarkus.cache.CacheResult;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import java.nio.ByteBuffer;

@ApplicationScoped
public class DeviceDataFormatService {
    
    @CacheResult(cacheName = "device-formats")
    public DeviceDataFormat getDeviceDataFormat(String deviceTypeId) {
        Log.debugf("Loading format for device type: %s", deviceTypeId);
        return createMockFormat(deviceTypeId);
    }
    
    private DeviceDataFormat createMockFormat(String deviceTypeId) {
        FlatBufferBuilder builder = new FlatBufferBuilder(1024);
        
        switch (deviceTypeId.toLowerCase()) {
            case "sensor", "temperature_sensor" -> {
                // Create field definitions
                int tempName = builder.createString("temperature");
                int tempType = builder.createString("double");
                int tempField = FieldDefinition.createFieldDefinition(builder, tempName, tempType, true);
                
                int unitName = builder.createString("unit");
                int unitType = builder.createString("string");
                int unitField = FieldDefinition.createFieldDefinition(builder, unitName, unitType, true);
                
                int[] fields = {tempField, unitField};
                int fieldsVector = DeviceDataFormat.createFieldsVector(builder, fields);
                
                int typeId = builder.createString(deviceTypeId);
                int version = builder.createString("1.0");
                
                DeviceDataFormat.startDeviceDataFormat(builder);
                DeviceDataFormat.addDeviceTypeId(builder, typeId);
                DeviceDataFormat.addSchemaVersion(builder, version);
                DeviceDataFormat.addFields(builder, fieldsVector);
                int format = DeviceDataFormat.endDeviceDataFormat(builder);
                
                builder.finish(format);
                ByteBuffer buf = builder.dataBuffer();
                return DeviceDataFormat.getRootAsDeviceDataFormat(buf);
            }
            
            case "humidity_sensor" -> {
                int humName = builder.createString("humidity");
                int humType = builder.createString("double");
                int humField = FieldDefinition.createFieldDefinition(builder, humName, humType, true);
                
                int[] fields = {humField};
                int fieldsVector = DeviceDataFormat.createFieldsVector(builder, fields);
                
                int typeId = builder.createString(deviceTypeId);
                int version = builder.createString("1.0");
                
                DeviceDataFormat.startDeviceDataFormat(builder);
                DeviceDataFormat.addDeviceTypeId(builder, typeId);
                DeviceDataFormat.addSchemaVersion(builder, version);
                DeviceDataFormat.addFields(builder, fieldsVector);
                int format = DeviceDataFormat.endDeviceDataFormat(builder);
                
                builder.finish(format);
                ByteBuffer buf = builder.dataBuffer();
                return DeviceDataFormat.getRootAsDeviceDataFormat(buf);
            }
            
            default -> throw new IllegalArgumentException("Unknown device type: " + deviceTypeId);
        }
    }
}