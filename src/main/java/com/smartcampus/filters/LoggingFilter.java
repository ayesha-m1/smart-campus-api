package com.smartcampus.filters;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.ext.Provider;
import java.io.IOException;
import java.util.logging.Logger;

@Provider
public class LoggingFilter implements ContainerRequestFilter, ContainerResponseFilter {
    
    private static final Logger logger = Logger.getLogger(LoggingFilter.class.getName());
    
    @Override
    public void filter(ContainerRequestContext requestContext) throws IOException {
        logger.info("=== INCOMING REQUEST ===");
        logger.info("Method: " + requestContext.getMethod());
        logger.info("URI: " + requestContext.getUriInfo().getRequestUri());
        logger.info("Headers: " + requestContext.getHeaders());
    }
    
    @Override
    public void filter(ContainerRequestContext requestContext, 
                       ContainerResponseContext responseContext) throws IOException {
        logger.info("=== OUTGOING RESPONSE ===");
        logger.info("Status: " + responseContext.getStatus());
        logger.info("Method: " + requestContext.getMethod());
        logger.info("URI: " + requestContext.getUriInfo().getRequestUri());
    }
}