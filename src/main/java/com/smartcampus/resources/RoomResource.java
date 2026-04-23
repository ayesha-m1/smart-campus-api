package com.smartcampus.resources;

import com.smartcampus.models.Room;
import com.smartcampus.storage.DataStore;
import com.smartcampus.exceptions.RoomNotEmptyException;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.Collection;

@Path("/api/v1/rooms")  
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class RoomResource {

    @GET
    public Response getAllRooms() {
        Collection<Room> rooms = DataStore.rooms.values();
        return Response.ok(rooms).build();
    }

    @POST
    public Response createRoom(Room room) {
        if (room.getId() == null || room.getId().isEmpty()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"Room ID is required\"}")
                    .build();
        }
        DataStore.rooms.put(room.getId(), room);
        return Response.status(Response.Status.CREATED).entity(room).build();
    }

    @GET
    @Path("/{id}")
    public Response getRoom(@PathParam("id") String id) {
        Room room = DataStore.rooms.get(id);
        if (room == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Room not found\"}")
                    .build();
        }
        return Response.ok(room).build();
    }

   @DELETE
@Path("/{id}")
public Response deleteRoom(@PathParam("id") String id) throws RoomNotEmptyException {
    Room room = DataStore.rooms.get(id);
    
    if (room == null) {
        return Response.status(Response.Status.NOT_FOUND)
                .entity("{\"error\":\"Room not found\"}")
                .build();
    }
    
    // THROW exception instead of returning error directly
    if (!room.getSensorIds().isEmpty()) {
        throw new RoomNotEmptyException("Room has active sensors. Cannot delete room with ID: " + id);
    }
    
    DataStore.rooms.remove(id);
    return Response.ok("{\"message\":\"Room deleted successfully\"}").build();
}
}