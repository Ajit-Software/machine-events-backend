package com.example.events.controller;

import com.example.events.entity.Event;
import com.example.events.service.EventService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/events")
public class EventController {

    private final EventService service;

    public EventController(EventService service) {
        this.service = service;
    }

    @PostMapping("/batch")
    public Map<String,Object> ingest(@RequestBody List<Event> events) {
        return service.ingest(events);
    }
}
