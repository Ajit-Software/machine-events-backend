package com.example.events.controller;

import com.example.events.entity.Event;
import com.example.events.repository.EventRepository;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/stats")
public class StatsController {

    private final EventRepository repo;

    public StatsController(EventRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public StatsResponse stats(@RequestParam String machineId,
                               @RequestParam Instant start,
                               @RequestParam Instant end) {

        List<Event> all = repo.findAll();

        long eventsCount = 0;
        long defects = 0;

        for (Event e : all) {
            if (!e.getMachineId().equals(machineId)) continue;
            if (e.getEventTime().isBefore(start)) continue;
            if (!e.getEventTime().isBefore(end)) continue;

            eventsCount++;

            if (e.getDefectCount() != -1) {
                defects += e.getDefectCount();
            }
        }

        double hours = (end.toEpochMilli() - start.toEpochMilli()) / 3600000.0;
        double avg = defects / hours;
        String status = avg < 2.0 ? "Healthy" : "Warning";

        return new StatsResponse(machineId, start, end,
                eventsCount, defects, avg, status);
    }
}

class StatsResponse {
    public String machineId;
    public Instant start;
    public Instant end;
    public long eventsCount;
    public long defectsCount;
    public double avgDefectRate;
    public String status;

    public StatsResponse(String m, Instant s, Instant e,
                         long ec, long dc, double avg, String st) {
        machineId = m;
        start = s;
        end = e;
        eventsCount = ec;
        defectsCount = dc;
        avgDefectRate = avg;
        status = st;
    }
}
