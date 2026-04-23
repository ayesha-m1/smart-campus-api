package com.smartcampus.resources;

import com.smartcampus.models.Room;
import com.smartcampus.models.Sensor;
import com.smartcampus.storage.DataStore;
import com.smartcampus.exceptions.LinkedResourceNotFoundException;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Path("/api/v1/sensors")  
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class SensorResource {

    // GET /api/v1/sensors - Get all sensors 
    @GET
    public Response getAllSensors(@QueryParam("type") String type) {
        List<Sensor> sensors = new ArrayList<>(DataStore.sensors.values());
        
        // Filter by type 
        if (type != null && !type.isEmpty()) {
            sensors = sensors.stream()
                    .filter(s -> s.getType().equalsIgnoreCase(type))
                    .collect(Collectors.toList());
        }
        
        return Response.ok(sensors).build();
    }

    // POST /api/v1/sensors - Create new sensor

@POST
public Response createSensor(Sensor sensor) throws LinkedResourceNotFoundException {
    
    
    if (sensor == null) {
        return Response.status(Response.Status.BAD_REQUEST)
                .entity("{\"error\":\"Request body is required\"}")
                .build();
    }
    
    if (sensor.getId() == null || sensor.getId().isEmpty()) {
        return Response.status(Response.Status.BAD_REQUEST)
                .entity("{\"error\":\"Sensor ID is required\"}")
                .build();
    }
    
    // Check if room exists
    if (!DataStore.rooms.containsKey(sensor.getRoomId())) {
        throw new LinkedResourceNotFoundException("Room with ID '" + sensor.getRoomId() + "' does not exist. Cannot create sensor.");
    }
    
    // Store the sensor
    DataStore.sensors.put(sensor.getId(), sensor);
    
    // Add sensor to room's list
    Room room = DataStore.rooms.get(sensor.getRoomId());
    if (room != null) {
        room.getSensorIds().add(sensor.getId());
    }
    
    return Response.status(Response.Status.CREATED).entity(sensor).build();
}

    // GET /api/v1/sensors/{id} - Get specific sensor
    @GET
    @Path("/{id}")
    public Response getSensor(@PathParam("id") String id) {
        Sensor sensor = DataStore.sensors.get(id);
        
        if (sensor == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Sensor not found\"}")
                    .build();
        }
        
        return Response.ok(sensor).build();
    }
    
    // DELETE /api/v1/sensors/{id} 
    @DELETE
    @Path("/{id}")
    public Response deleteSensor(@PathParam("id") String id) {
        Sensor sensor = DataStore.sensors.remove(id);
        
        if (sensor == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Sensor not found\"}")
                    .build();
        }
        
        // Remove sensor from room
        com.smartcampus.models.Room room = DataStore.rooms.get(sensor.getRoomId());
        if (room != null) {
            room.getSensorIds().remove(id);
        }
        
        return Response.ok("{\"message\":\"Sensor deleted successfully\"}").build();
    }
}