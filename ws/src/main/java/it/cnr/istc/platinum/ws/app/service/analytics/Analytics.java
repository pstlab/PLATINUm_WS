package it.cnr.istc.platinum.ws.app.service.analytics;

import com.mongodb.client.*;
import com.mongodb.client.model.*;
import org.bson.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import static com.mongodb.client.model.Filters.*;

@Service
public class Analytics {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(Analytics.class);
    private final MongoDatabase database;
    private final Map<String,String> collections;
    private final String events;
    private final Path journal;
    private final ScheduledExecutorService writer = Executors.newSingleThreadScheduledExecutor();
    private final String run = UUID.randomUUID().toString();
    private long sequence;
    private long fileTime;
    private volatile String storageError;
    private volatile String journalError;
    public static final ThreadLocal<String> REQUEST = new ThreadLocal<>();
    private boolean indexed;
    private volatile String connectionStatus = "checking";

    public Analytics(MongoClient client,
            @Value("${service.analytics.database:platinum}") String database,
            @Value("${service.analytics.planning-collection:analytics_planning}") String planning,
            @Value("${service.analytics.acting-collection:analytics_acting}") String acting,
            @Value("${service.analytics.request-collection:analytics_requests}") String requests,
            @Value("${service.analytics.event-collection:analytics_session_events}") String events,
            @Value("${service.analytics.journal:${application.home}/analytics-spool}") String journal) {
        this.database = client.getDatabase(database).withWriteConcern(com.mongodb.WriteConcern.JOURNALED);
        this.collections = Map.of("planning", planning, "acting", acting, "requests", requests);
        if (new HashSet<>(List.of(planning, acting, requests, events)).size() != 4)
            throw new IllegalArgumentException("Analytics collections must have distinct names");
        this.events = events;
        this.journal = Path.of(journal);
    }

    @PostConstruct void start() { writer.scheduleWithFixedDelay(this::flush, 0, 2, TimeUnit.SECONDS); }
    @PreDestroy void stop() { writer.shutdownNow(); }

    public String begin(String kind, Document payload) {
        String id = UUID.randomUUID().toString();
        record(kind, id, "RECEIVED", payload, new Document("status", "RECEIVED").append("requestId", REQUEST.get()));
        return id;
    }

    public synchronized void record(String kind, String id, String type, Document payload, Document summary) {
        if (id == null) return;
        try {
            Files.createDirectories(journal);
            fileTime = Math.max(fileTime, System.currentTimeMillis());
            String eventId = UUID.randomUUID().toString();
            Document event = new Document("_id", eventId).append("sessionId", id).append("kind", kind)
                .append("timestamp", new Date()).append("sequence", ++sequence).append("runId", run)
                .append("type", type).append("payload", payload).append("summary", summary);
            Path file = Files.createTempFile(journal, "writing-", ".tmp");
            try {
                Files.writeString(file, event.toJson(), StandardOpenOption.SYNC);
                Files.move(file, journal.resolve(String.format(Locale.ROOT, "%019d-%019d-%s.json", fileTime, sequence, eventId)), StandardCopyOption.ATOMIC_MOVE);
            } finally { Files.deleteIfExists(file); }
        } catch (Exception e) {
            journalError = e.toString();
            LOG.error("Unable to record analytics event {} for {}", type, id, e);
        }
    }

    private List<Path> pending() throws java.io.IOException {
        if (!Files.isDirectory(journal)) return List.of();
        try (var files = Files.list(journal)) {
            return files.filter(p -> p.toString().endsWith(".json")).sorted().toList();
        }
    }

    void flush() {
        try {
            database.runCommand(new Document("ping", 1));
            connectionStatus = "connected";
        } catch (com.mongodb.MongoException e) {
            connectionStatus = "disconnected";
            recordStorageError(e);
            return;
        }

        try {
            if (!indexed) {
                database.getCollection(events).createIndex(Indexes.ascending("sessionId", "timestamp", "sequence", "_id"));
                for (String name : collections.values()) database.getCollection(name).createIndex(Indexes.descending("startedAt", "_id"));
                indexed = true;
            }
            for (Path file : pending()) {
                Document event = Document.parse(Files.readString(file));
                Document summary = (Document) event.remove("summary");
                storePayload(event);
                database.getCollection(events).replaceOne(eq("_id", event.getString("_id")), event, new ReplaceOptions().upsert(true));
                summary.append("updatedAt", event.getDate("timestamp")).append("lastEvent", event.getString("type"));
                Document initial = new Document("startedAt", event.getDate("timestamp")).append("runId", event.getString("runId"))
                    .append("kind", event.getString("kind")).append("schemaVersion", 1);
                collection(event.getString("kind")).updateOne(eq("_id", event.getString("sessionId")),
                    new Document("$set", summary).append("$setOnInsert", initial), new UpdateOptions().upsert(true));
                Files.delete(file);
            }
            storageError = null;
        } catch (Exception e) {
            recordStorageError(e);
        }
    }

    private void recordStorageError(Exception error) {
        if (!Objects.equals(storageError, error.toString())) LOG.warn("Analytics writes pending: {}", error.toString());
        storageError = error.toString();
    }

    private com.mongodb.client.gridfs.GridFSBucket bucket() {
        return com.mongodb.client.gridfs.GridFSBuckets.create(database, "analytics_payloads");
    }

    private void storePayload(Document event) {
        byte[] bytes = event.get("payload", Document.class).toJson().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        if (bytes.length <= 512 * 1024) return;
        String id = event.getString("_id");
        var bucket = bucket();
        if (bucket.find(eq("_id", id)).first() == null) {
            database.getCollection("analytics_payloads.chunks").deleteMany(eq("files_id", id));
            bucket.uploadFromStream(new org.bson.BsonString(id), id, new java.io.ByteArrayInputStream(bytes));
        }
        event.remove("payload");
        event.put("payloadRef", id);
    }

    public Document health() {
        int pending = -1;
        try { pending = pending().size(); } catch (java.io.IOException ignored) { }
        return new Document("database", database.getName()).append("runId", run).append("pending", pending)
            .append("connectionStatus", connectionStatus)
            .append("collections", new Document(collections).append("events", events))
            .append("storageError", storageError).append("journalError", journalError);
    }

    private MongoCollection<Document> collection(String kind) {
        String name = collections.get(kind);
        if (name == null) throw new IllegalArgumentException("Unknown report kind");
        return database.getCollection(name);
    }

    public FindIterable<Document> reports(String kind, String status, Instant from, Instant to) {
        var filters = new ArrayList<org.bson.conversions.Bson>();
        if (status != null && !status.isBlank()) filters.add(eq("status", status));
        if (from != null) filters.add(gte("startedAt", Date.from(from)));
        if (to != null) filters.add(lte("startedAt", Date.from(to)));
        return collection(kind).find(filters.isEmpty() ? new Document() : and(filters)).sort(Sorts.descending("startedAt", "_id"));
    }

    public Document report(String kind, String id) { return collection(kind).find(eq("_id", id)).first(); }

    public FindIterable<Document> events(String kind, String id) {
        return database.getCollection(events).find(and(eq("kind", kind), eq("sessionId", id)))
            .sort(Sorts.ascending("timestamp", "sequence", "_id"));
    }

    public Document resolve(Document event) throws java.io.IOException {
        if (event != null && event.containsKey("payloadRef")) {
            try (var stream = bucket().openDownloadStream(new org.bson.BsonString(event.getString("payloadRef")))) {
                event.put("payload", Document.parse(new String(stream.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)));
            }
        }
        return event;
    }

    public Document event(String id) { return database.getCollection(events).find(eq("_id", id)).first(); }
}
