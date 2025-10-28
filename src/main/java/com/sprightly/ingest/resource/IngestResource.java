package com.sprightly.ingest.resource;

import com.sprightly.ingest.factory.DataMapperFactory;
import com.sprightly.ingest.mapper.DataMapper;
import com.sprightly.ingest.fb.DeviceDataFormat;
import com.sprightly.ingest.service.DeviceDataFormatService;
import io.quarkus.logging.Log;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponses;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/api/v1/ingest")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Device Ingest", description = "Endpoints for ingesting device data")
public class IngestResource {
    
    @Inject
    DataMapperFactory mapperFactory;
    
    @Inject
    DeviceDataFormatService formatService;
    
    @POST
    @Path("/{deviceTypeId}/{deviceId}")
    @Consumes("application/x-flatbuffer")
    @Operation(
        summary = "Ingest single device record",
        description = "Accepts a single flatbuffer-encoded device record and stores it in the database"
    )
    @APIResponses({
        @APIResponse(
            responseCode = "202",
            description = "Record accepted and queued for processing",
            content = @Content(
                mediaType = MediaType.APPLICATION_JSON,
                schema = @Schema(implementation = IngestResponse.class)
            )
        ),
        @APIResponse(
            responseCode = "400",
            description = "Invalid request - malformed data or unknown device type",
            content = @Content(
                mediaType = MediaType.APPLICATION_JSON,
                schema = @Schema(implementation = ErrorResponse.class)
            )
        ),
        @APIResponse(
            responseCode = "500",
            description = "Internal server error",
            content = @Content(
                mediaType = MediaType.APPLICATION_JSON,
                schema = @Schema(implementation = ErrorResponse.class)
            )
        )
    })
    public Response ingestSingleRecord(
            @Parameter(
                description = "Type of device (e.g., temperature_sensor, humidity_sensor)",
                required = true,
                example = "temperature_sensor"
            )
            @PathParam("deviceTypeId") String deviceTypeId,
            
            @Parameter(
                description = "Unique identifier for the device",
                required = true,
                example = "sensor-001"
            )
            @PathParam("deviceId") String deviceId,
            
            @Parameter(
                description = "flatbuffer-encoded device record",
                required = true
            )
            byte[] record) {
        
        Log.infof("Receiving record for device %s of type %s", deviceId, deviceTypeId);
        
        try {
            DeviceDataFormat format = formatService.getDeviceDataFormat(deviceTypeId);
            DataMapper mapper = mapperFactory.createMapper(deviceTypeId);
            
            mapper.writeRecord(deviceId, record, format);
            
            return Response.accepted()
                    .entity(new IngestResponse(1, "Record accepted"))
                    .build();
                    
        } catch (IllegalArgumentException e) {
            Log.warnf("Validation error for device %s: %s", deviceId, e.getMessage());
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(new ErrorResponse(e.getMessage()))
                    .build();
                    
        } catch (Exception e) {
            Log.errorf(e, "Failed to ingest record for device %s", deviceId);
            return Response.serverError()
                    .entity(new ErrorResponse("Internal server error"))
                    .build();
        }
    }
    
    @POST
    @Path("/{deviceTypeId}/{deviceId}/batch")
    @Consumes("application/x-flatbuffer")
    @Operation(
        summary = "Ingest batch of device records",
        description = "Accepts multiple flatbuffer-encoded device records in a single request"
    )
    @APIResponses({
        @APIResponse(
            responseCode = "202",
            description = "Batch accepted and queued for processing",
            content = @Content(
                mediaType = MediaType.APPLICATION_JSON,
                schema = @Schema(implementation = IngestResponse.class)
            )
        ),
        @APIResponse(
            responseCode = "400",
            description = "Invalid request",
            content = @Content(
                mediaType = MediaType.APPLICATION_JSON,
                schema = @Schema(implementation = ErrorResponse.class)
            )
        ),
        @APIResponse(
            responseCode = "500",
            description = "Internal server error",
            content = @Content(
                mediaType = MediaType.APPLICATION_JSON,
                schema = @Schema(implementation = ErrorResponse.class)
            )
        )
    })
    public Response ingestBatchRecords(
            @Parameter(
                description = "Type of device",
                required = true,
                example = "temperature_sensor"
            )
            @PathParam("deviceTypeId") String deviceTypeId,
            
            @Parameter(
                description = "Unique identifier for the device",
                required = true,
                example = "sensor-001"
            )
            @PathParam("deviceId") String deviceId,
            
            @Parameter(
                description = "Array of flatbuffer-encoded device records",
                required = true
            )
            byte[][] records) {
        
        Log.infof("Receiving batch of %d records for device %s", records.length, deviceId);
        
        try {
            DeviceDataFormat format = formatService.getDeviceDataFormat(deviceTypeId);
            DataMapper mapper = mapperFactory.createMapper(deviceTypeId);
            
            mapper.writeRecords(deviceId, records, format);
            
            return Response.accepted()
                    .entity(new IngestResponse(records.length, "Batch accepted"))
                    .build();
                    
        } catch (Exception e) {
            Log.errorf(e, "Failed to ingest batch for device %s", deviceId);
            return Response.serverError()
                    .entity(new ErrorResponse("Batch processing failed"))
                    .build();
        }
    }
    
    @GET
    @Path("/health")
    @Operation(
        summary = "Health check",
        description = "Simple health check to verify the ingest API is running"
    )
    @APIResponse(
        responseCode = "200",
        description = "API is healthy",
        content = @Content(
            mediaType = MediaType.APPLICATION_JSON,
            schema = @Schema(implementation = HealthResponse.class)
        )
    )
    public Response health() {
        return Response.ok(new HealthResponse("ok", "Ingest API is running")).build();
    }
    
    @Schema(description = "Successful ingestion response")
    public record IngestResponse(
        @Schema(description = "Number of records processed", example = "1")
        int recordCount,
        
        @Schema(description = "Status message", example = "Record accepted")
        String message
    ) {}
    
    @Schema(description = "Error response")
    public record ErrorResponse(
        @Schema(description = "Error message", example = "Unknown device type: xyz")
        String error
    ) {}
    
    @Schema(description = "Health check response")
    public record HealthResponse(
        @Schema(description = "Status", example = "ok")
        String status,
        
        @Schema(description = "Message", example = "Ingest API is running")
        String message
    ) {}
}