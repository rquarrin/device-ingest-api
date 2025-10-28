package com.sprightly.ingest.mapper;

import com.sprightly.ingest.fb.DeviceDataFormat;

public interface DataMapper {
    void writeRecord(String deviceId, byte[] record, DeviceDataFormat deviceDataFormat);
    
    default void writeRecords(String deviceId, byte[][] records, DeviceDataFormat deviceDataFormat) {
        for (byte[] record : records) {
            writeRecord(deviceId, record, deviceDataFormat);
        }
    }
}