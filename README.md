# Machine Events Backend

## Project Overview
This project is a backend application that collects machine event data from a factory, stores it in a database and provides basic statistics to understand machine health and defects.
It is built using **Java, Spring Boot, and MySQL** and runs completely on a local machine.

## What Does This Project Do?

- Receives machine events through REST APIs  
- Validates incoming data  
- Avoids duplicate events  
- Stores data safely in a database  
- Provides statistics for machines over a time period  

## Technologies Used
- Java 21  
- Spring Boot  
- Spring Data JPA  
- MySQL  
- Maven  

## How the System Works (Architecture)

Machine/Client --> Spring Boot REST API --> Service Logic --> Database(MySQL)

- Controllers receive API requests  
- Service layer handles validation and logic  
- Database stores all events  

---

## Event Deduplication & Update Logic

- Each event has a unique `eventId`
- If the same event is sent again:
  - Same data → ignored (duplicate)
  - Different data → updated only if newer
- This prevents incorrect or repeated data

---

## Thread Safety (Handling Multiple Requests)

- Multiple machines can send data at the same time
- The system uses:
- Database transactions
- Database row locking
- This ensures data is not corrupted when many requests arrive together



## Data Storage

All events are stored in a MySQL table with:
- Event ID  
- Event time  
- Machine ID  
- Duration  
- Defect count  

The database ensures event IDs are unique.

## Performance Approach

- Events are ingested in batches
- A single database transaction is used per batch
- This allows processing of large event batches efficiently

## Validations & Edge Cases

- Events with invalid duration are rejected
- Events too far in the future are rejected
- Defect count `-1` is treated as unknown and ignored in stats

### Prerequisites
- Java 21
- Maven
- MySQL


