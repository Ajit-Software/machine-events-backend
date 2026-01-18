package com.example.events.service;

import com.example.events.entity.Event;
import com.example.events.repository.EventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
public class EventService {

    private final EventRepository repo;

    public EventService(EventRepository repo) {
        this.repo = repo;
    }

    @Transactional
    public Map<String, Object> ingest(List<Event> events) {

        int accepted = 0, deduped = 0, updated = 0, rejected = 0;
        List<Map<String,String>> rejections = new ArrayList<>();

        for (Event e : events) {

            // overwrite receivedTime (rule)
            e.setReceivedTime(Instant.now());

            // ---------- Validation ----------
            if (e.getDurationMs() < 0 || e.getDurationMs() > 6 * 60 * 60 * 1000) {
                rejected++;
                rejections.add(reason(e,"INVALID_DURATION"));
                continue;
            }

            if (e.getEventTime().isAfter(Instant.now().plusSeconds(15 * 60))) {
                rejected++;
                rejections.add(reason(e,"FUTURE_EVENT_TIME"));
                continue;
            }

            // ---------- Thread-safe dedupe ----------
            Optional<Event> existingOpt =
                    repo.findByEventIdForUpdate(e.getEventId());

            if (existingOpt.isPresent()) {
                Event old = existingOpt.get();

                if (samePayload(old, e)) {
                    deduped++;
                } else {
                    if (e.getReceivedTime().isAfter(old.getReceivedTime())) {
                        e.setId(old.getId());
                        repo.save(e);
                        updated++;
                    }
                }
            } else {
                repo.save(e);
                accepted++;
            }
        }

        Map<String,Object> res = new HashMap<>();
        res.put("accepted", accepted);
        res.put("deduped", deduped);
        res.put("updated", updated);
        res.put("rejected", rejected);
        res.put("rejections", rejections);

        return res;
    }

    private boolean samePayload(Event a, Event b) {
        return Objects.equals(a.getMachineId(), b.getMachineId()) &&
               a.getDurationMs() == b.getDurationMs() &&
               a.getDefectCount() == b.getDefectCount() &&
               Objects.equals(a.getEventTime(), b.getEventTime());
    }

    private Map<String,String> reason(Event e, String r) {
        Map<String,String> m = new HashMap<>();
        m.put("eventId", e.getEventId());
        m.put("reason", r);
        return m;
    }
}
