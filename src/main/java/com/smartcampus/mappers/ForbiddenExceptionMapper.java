package com.smartcampus.mappers;

import com.smartcampus.exceptions.SensorUnavailableException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import java.util.HashMap;
import java.util.Map;

@Provider
public class ForbiddenExceptionMapper implements ExceptionMapper<SensorUnavailableException> {
    
    @Override
    public Response toResponse(SensorUnavailableException exception) {
        Map<String, String> error = new HashMap<>();
        error.put("error", exception.getMessage());
        error.put("status", "403");
        
        return Response.status(Response.Status.FORBIDDEN)
                .entity(error)
                .build();
    }
}