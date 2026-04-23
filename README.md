# Smart Campus API - Coursework Submission

## API Overview

This RESTful API provides a complete smart campus management system for rooms and environmental sensors, built exclusively with JAX-RS (Jersey) following REST architectural principles. The API maintains all data in-memory using thread-safe ConcurrentHashMap collections, ensuring no external database dependencies while supporting concurrent request handling. The service implements a versioned entry point at `/api/v1` with HATEOAS principles, returning discoverable resource links that guide client applications through available operations.

The API implements five core functional areas as required by the coursework specification. Room management supports full CRUD operations with business logic that prevents deletion of rooms containing active sensors (returning HTTP 409 Conflict). Sensor management enforces referential integrity by validating room existence before sensor creation (returning HTTP 422 Unprocessable Entity for invalid references) and supports filtered retrieval via optional query parameters like `?type=CO2`. Historical readings are managed through a proper sub-resource locator pattern where `/sensors/{id}/readings` delegates to a dedicated SensorReadingResource class, maintaining the parent sensor's `currentValue` field with each new reading.

Comprehensive error handling protects the API from information leakage through a global exception mapper that intercepts all unhandled exceptions and returns generic HTTP 500 responses without exposing Java stack traces. Specific business rule violations trigger custom exceptions mapped to appropriate HTTP status codes: 409 Conflict for room deletion with sensors, 422 Unprocessable Entity for missing room references, and 403 Forbidden for reading attempts on maintenance-mode sensors. A custom logging filter implements cross-cutting observability by capturing HTTP method, URI, and response status for every incoming request and outgoing response using `java.util.logging.Logger`, demonstrating separation of concerns in enterprise API design.



########################################################################################################################################

## Setup Instructions

### Prerequisites
- Java 11 or higher
- Maven 3.6+

### Build and Run
```bash
# Clone the repository
git clone https://github.com/YOUR_USERNAME/smart-campus-api.git
cd smart-campus-api

# Build the project
mvn clean compile

# Run the application
mvn exec:java

# Server starts at: http://localhost:9000



# 1. Discovery endpoint
curl -X GET http://localhost:9000/api/v1

# 2. Create a room
curl -X POST http://localhost:9000/api/v1/rooms \
  -H "Content-Type: application/json" \
  -d '{"id":"room101","name":"Lecture Hall","capacity":100}'

# 3. Get all rooms
curl -X GET http://localhost:9000/api/v1/rooms

# 4. Create a sensor (valid room)
curl -X POST http://localhost:9000/api/v1/sensors \
  -H "Content-Type: application/json" \
  -d '{"id":"sensor1","type":"CO2","status":"ACTIVE","currentValue":0,"roomId":"room101"}'

# 5. Filter sensors by type
curl -X GET "http://localhost:9000/api/v1/sensors?type=CO2"

# 6. Add reading to sensor
curl -X POST http://localhost:9000/api/v1/sensors/sensor1/readings \
  -H "Content-Type: application/json" \
  -d '{"id":"reading1","value":450.5,"timestamp":0}'

# 7. Try to delete room with sensors (should fail - 409)
curl -X DELETE http://localhost:9000/api/v1/rooms/room101

# 8. Try to create sensor with invalid room (should fail - 422)
curl -X POST http://localhost:9000/api/v1/sensors \
  -H "Content-Type: application/json" \
  -d '{"id":"sensor2","type":"TEMP","status":"ACTIVE","currentValue":0,"roomId":"invalid"}'

#############################################################################################################
#############################################################################################################



Answers
Part 1: Service Architecture & Setup
Q1: Explain the default lifecycle of a JAX-RS Resource class. Is a new instance instantiated for every incoming request, or does the runtime treat it as a singleton? Elaborate on how this architectural decision impacts the way you manage and synchronize your in-memory data structures.
By default, JAX-RS creates a NEW instance of my resource class for EVERY request that comes in. This means if 10 users send requests at the same time, the server creates 10 separate objects. It does NOT use a singleton (one shared object) by default.
This impacts my data storage because I use HashMaps to store rooms and sensors. Since HashMaps are shared across all requests, multiple users could try to modify the same data at the same time. This creates a "race condition" - imagine two people trying to write on the same paper at once. Things can get messy!
To fix this, I used ConcurrentHashMap instead of regular HashMap. ConcurrentHashMap handles multiple threads safely without me writing complex synchronization code. For example, if two POST requests try to create a room with the same ID at the exact same time, ConcurrentHashMap makes sure only one succeeds. Without this, data could get corrupted or lost. The alternative would be using "synchronized" blocks, but ConcurrentHashMap is simpler and more efficient for my use case.
Q2: Why is the provision of "Hypermedia" (HATEOAS) considered a hallmark of advanced RESTful design? How does this approach benefit client developers compared to static documentation?
HATEOAS means my API sends links along with the data, telling clients what they can do next. My discovery endpoint at GET /api/v1 returns resource links like "/api/v1/rooms" and "/api/v1/sensors". This is like a restaurant menu that not only shows the dishes but also tells you the price and how to order them.
The main benefit is that clients don't need to hardcode URLs. They just follow the links I provide. If I change my URL structure later (for example, from "/api/v1/rooms" to "/api/v2/classrooms"), clients using HATEOAS still work because they follow the link I give them. Clients using static documentation would break because their hardcoded URL is now wrong.
Static documentation gets outdated quickly. Developers forget to update it, or they update the code but forget the docs. HATEOAS is always up-to-date because the API itself tells you what to do. This makes the API "self-discoverable" - anyone can explore it like a website, without reading external documentation. For client developers, this means less time reading docs and more time coding.
Part 2: Room Management
Q3: When returning a list of rooms, what are the implications of returning only IDs versus returning the full room objects? Consider network bandwidth and client side processing.
Returning full room objects means sending all data (id, name, capacity, sensorIds) for every room. Returning only IDs means sending just the identifier, like ["room101", "room102"].
Full objects (what I did):
More network bandwidth - If I have 1000 rooms, sending everything uses more internet data
Fewer client requests - The client gets all information in one go
Client works less - No need to ask for details separately
Only IDs:
Less network bandwidth - Much smaller response size
More client requests - Client must ask for each room's details separately (1000 extra requests!)
Client works more - More processing to get complete data
My choice: I returned full objects because this is a small campus with few rooms. It's simpler for client developers. For a real university with 500+ rooms, I would add pagination (return 20 rooms at a time) and allow clients to choose whether they want full objects or just IDs using a query parameter like ?fields=id,name.


Q4: Is the DELETE operation idempotent in your implementation? Provide detailed justification.
Yes, my DELETE operation is idempotent. Idempotent means calling the same request multiple times has the same effect as calling it once.
Here's what happens in my code:
First DELETE request:
Room exists in my HashMap
I remove it
Return 200 OK with message "Room deleted successfully"
Second DELETE request (same room ID):
Room no longer exists in HashMap
I return 404 Not Found with error "Room not found"
The key point: After both requests finish, the server state is identical - the room is gone. The first request deleted it. The second request does nothing because it's already gone. The final result is the same regardless of how many times you call DELETE.
This is important for clients. If a client sends DELETE and doesn't get a response (network timeout), they can safely try again without worrying about deleting something twice. Some APIs might return an error on second delete, but that's still idempotent because the resource stays deleted. My implementation correctly handles this by returning 404 on subsequent deletes.
Part 3: Sensor Operations & Linking
Q5: Explain the technical consequences if a client attempts to send data in a different format than @Consumes(MediaType.APPLICATION_JSON). How does JAX-RS handle this mismatch?
If a client sends data in the wrong format (like XML or plain text) to my POST endpoint that expects JSON, JAX-RS automatically rejects the request and returns a 415 Unsupported Media Type error.
What happens step by step:
Client sends POST request with Content-Type: application/xml (wrong!)
JAX-RS framework checks the request before it reaches my code
It sees my @Consumes(MediaType.APPLICATION_JSON) annotation
It compares with the client's Content-Type header - they don't match
JAX-RS immediately returns 415 response WITHOUT calling my method
Important: My resource method never runs. The request is blocked at the "front door." The client gets an error telling them to fix their Content-Type header.
The fix for client: They must set Content-Type: application/json header and send valid JSON. Without the correct header, they cannot access my endpoint at all. This protects my API from invalid data.
Q6: Contrast @QueryParam vs PathParam for filtering. Why is query parameter approach superior for filtering and searching collections?
PathParam bad for filtering: GET /api/v1/sensors/type/CO2
The "CO2" is part of the URL path
Cannot be optional - the URL forces a type
To get all sensors, you'd need a separate endpoint
Adding more filters creates weird and long URLs
Order matters - you must know the exact URL structure
QueryParam good for filtering: GET /api/v1/sensors?type=CO2
The filter is in the query string (after ?)
Optional - can be omitted to get all sensors
Multiple filters are easy: ?type=CO2&status=ACTIVE
Order doesn't matter
Easy to add new filters without changing URL structure
Why QueryParam is superior:
REST conventions say: Path = resource identity, Query = filtering
Developers expect filters in query parameters
Query parameters are naturally optional
Works with standard web forms
Easier for caching systems to understand
My implementation uses @QueryParam("type") String type which gives me clean, readable code that follows REST best practices.
Part 4: Sub-Resources
Q7: Discuss the architectural benefits of the Sub-Resource Locator pattern. How does delegating logic to separate classes help manage complexity?
The Sub-Resource Locator pattern means my SensorResource class returns a separate SensorReadingResource class for readings. Instead of putting all reading logic inside SensorResource, I split it into two classes.
With this pattern (My approach):
SensorResource only handles sensor operations (create, read, delete)
SensorReadingResource only handles reading operations
Each class has one clear job
Benefits:
Single Responsibility - Each class has one job, making code easier to understand
Easier to test - Test SensorReadingResource separately from SensorResource
Cleaner code - No giant 500-line files that are hard to read
Reusable - Same ReadingResource could be used by other resources
Team friendly - Multiple developers can work on different resources without conflicts
Easier to debug - When readings have bugs, you know exactly which file to check
This pattern is essential for large APIs. It keeps my code organized, maintainable, and easy to understand. Without it, my SensorResource file would become messy and hard to manage as I add more features.
Part 5: Error Handling
Q8: Why is HTTP 422 often considered more semantically accurate than 404 when the issue is a missing reference inside a valid JSON payload?
404 Not Found means: "The URL you requested does not exist on this server"
422 Unprocessable Entity means: "Your request syntax is correct, but your data has an error"
Example from my API:
Client sends: POST /api/v1/sensors with {"roomId": "room999"} but room999 doesn't exist.
Why NOT 404:
The URL /api/v1/sensors exists and is correct
The server found the endpoint
The problem isn't the URL - it's the DATA inside the request
Why 422 IS correct:
The JSON format is valid proper syntax
The business rule "roomId must exist" failed
The request cannot be processed even though it's well-formed


Using 422 tells the client exactly what went wrong - their data is invalid. Using 404 would mislead them into thinking the endpoint is wrong. My implementation correctly returns 422 with a JSON error message explaining which roomId doesn't exist.
Q9: From a cybersecurity standpoint, explain the risks associated with exposing internal Java stack traces to external API consumers.
Exposing stack traces is like giving a thief your house blueprints. It reveals dangerous information that attackers can use.
What stack traces reveal:
Internal package structure - Like com.smartcampus.resources.SensorResource
File paths and line numbers - Shows exactly where my code might have vulnerabilities
Technology versions - Jersey, Grizzly versions (attackers search for known security holes)
Server configuration - Internal paths and system details
Business logic - Attackers can understand how my code works
What attackers can do with this info:
Find specific vulnerabilities to exploit
Craft targeted attacks (not just random guessing)
Understand my business logic to bypass restrictions
Map my entire application structure
My implementation: I have a GlobalExceptionMapper that catches ALL exceptions. It logs the full stack trace to my server console] for debugging  but returns only a generic message to the client: "Internal server error. Please contact administrator."
No internal Java details ever reach the client. This is standard security practice for production APIs and is required by my coursework rubric.
Q10: Why is it advantageous to use JAX-RS filters for logging rather than manual Logger statements in every resource method?
JAX-RS filters are like security cameras covering every entrance - one system watches everything. Manual logging is like having a guard at each door - inefficient and easy to miss.
Without filters (Manual approach - BAD):
I would need to write logger statements in every single method (GET, POST, DELETE for rooms, sensors, readings). That's about 15 methods × 2 logger lines = 30+ lines of repetitive code. Easy to forget when adding new features.
With filters (My approach - GOOD):
One LoggingFilter class handles everything automatically. It implements ContainerRequestFilter and ContainerResponseFilter to catch every request and response.
Benefits of filters:
DRY Principle - Write logging code once, not 30 times
Consistent - Every request gets logged the exact same way
No forgetting - New resources automatically get logging
Clean code - Resource classes focus on business logic only
Easy changes - Want to add timestamp to logs? Change one file, not 15
Separation of concerns - Logging doesn't clutter my business code
My LoggingFilter automatically logs HTTP method, URI, and status code for every single request and response. This gives me complete observability without writing any logging code in my resource classes. The console output shows everything I need to debug issues.

