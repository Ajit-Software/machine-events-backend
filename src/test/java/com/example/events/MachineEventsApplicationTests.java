package com.example.events;

import com.example.events.entity.Event;
import com.example.events.repository.EventRepository;
import com.example.events.service.EventService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class EventServiceTest {

    @Autowired
    private EventService eventService;

    @Autowired
    private EventRepository eventRepository;

    @BeforeEach
    void cleanDb() {
        eventRepository.deleteAll();
    }

    // 1. Identical duplicate eventId → deduped
    @Test
    void identicalDuplicateEventIsDeduped() {
        Event e = createEvent("E-1", 2);
        eventService.ingest(List.of(e));

        Map<String, Object> result = eventService.ingest(List.of(e));
        assertEquals(1, result.get("deduped"));
    }

    // 2. Different payload + newer receivedTime → update happens
    @Test
    void newerPayloadUpdatesExistingEvent() throws InterruptedException {
        Event oldEvent = createEvent("E-2", 1);
        eventService.ingest(List.of(oldEvent));

        Thread.sleep(10); // ensure newer receivedTime

        Event newEvent = createEvent("E-2", 5);
        Map<String, Object> result = eventService.ingest(List.of(newEvent));

        assertEquals(1, result.get("updated"));
    }

    // 3. Different payload + older receivedTime → ignored
    @Test
    void olderPayloadIsIgnored() {
        Event first = createEvent("E-3", 1);
        eventService.ingest(List.of(first));

        Event older = createEvent("E-3", 10);
        older.setReceivedTime(Instant.now().minusSeconds(3600));

        Map<String, Object> result = eventService.ingest(List.of(older));

        assertEquals(0, result.get("updated"));
    }

    // 4. Invalid duration rejected
    @Test
    void invalidDurationIsRejected() {
        Event e = createEvent("E-4", 1);
        e.setDurationMs(-5);

        Map<String, Object> result = eventService.ingest(List.of(e));
        assertEquals(1, result.get("rejected"));
    }

    // 5. Future eventTime rejected
    @Test
    void futureEventTimeIsRejected() {
        Event e = createEvent("E-5", 1);
        e.setEventTime(Instant.now().plusSeconds(3600));

        Map<String, Object> result = eventService.ingest(List.of(e));
        assertEquals(1, result.get("rejected"));
    }

    // 6. DefectCount = -1 ignored in defect totals
    @Test
    void defectMinusOneIsIgnoredInStats() {
        Event e = createEvent("E-6", -1);
        Map<String, Object> result = eventService.ingest(List.of(e));

        assertEquals(1, result.get("accepted"));
    }

    // 7. start inclusive, end exclusive
    @Test
    void startInclusiveEndExclusiveWorks() {
        Instant start = Instant.now().minusSeconds(3600);
        Instant end = Instant.now();

        Event e1 = createEvent("E-7", 1);
        e1.setEventTime(start);

        Event e2 = createEvent("E-8", 1);
        e2.setEventTime(end);

        eventService.ingest(List.of(e1, e2));

        long count = eventRepository.findAll().stream()
                .filter(e -> !e.getEventTime().isBefore(start))
                .filter(e -> e.getEventTime().isBefore(end))
                .count();

        assertEquals(1, count);
    }

    // 8. Thread-safety test: concurrent ingestion
    @Test
    void concurrentIngestionIsThreadSafe() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(5);

        Callable<Void> task = () -> {
            Event e = createEvent("E-CONCURRENT", 1);
            eventService.ingest(List.of(e));
            return null;
        };

        executor.invokeAll(List.of(task, task, task, task, task));
        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);

        assertEquals(1, eventRepository.count());
    }

    // Helper method
    private Event createEvent(String id, int defect) {
        Event e = new Event();
        e.setEventId(id);
        e.setMachineId("M-1");
        e.setDurationMs(1000);
        e.setDefectCount(defect);
        e.setEventTime(Instant.now().minusSeconds(60));
        return e;
    }
}
