package com.smartcampus;

import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;
import org.glassfish.jersey.server.ResourceConfig;
import org.glassfish.jersey.jackson.JacksonFeature;  

import java.net.URI;

public class Main {
    public static void main(String[] args) {
        String baseUri = "http://localhost:9000/";
        ResourceConfig config = new ResourceConfig();
        
        // Register your resources and providers
        config.packages("com.smartcampus.resources");
        config.packages("com.smartcampus.mappers");
        config.packages("com.smartcampus.filters");
        
       
        config.register(JacksonFeature.class);
        
        HttpServer server = GrizzlyHttpServerFactory.createHttpServer(URI.create(baseUri), config);
        
        System.out.println("=========================================");
        System.out.println(" Smart Campus API is running!");
        System.out.println("=========================================");
        System.out.println(" Base URL: http://localhost:9000/");
        System.out.println(" Discovery: http://localhost:9000/api/v1");
        System.out.println(" Rooms: http://localhost:9000/api/v1/rooms");
        System.out.println(" Sensors: http://localhost:9000/api/v1/sensors");
        System.out.println("=========================================");
        System.out.println(" Press CTRL+C to stop the server");
        System.out.println("=========================================");
    }
}