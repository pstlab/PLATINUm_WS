package it.cnr.istc.platinum.ws.app.service.analytics;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.bson.Document;
import com.mongodb.client.MongoClients;
import java.nio.file.*;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named="ANALYTICS_TEST_MONGO_URI", matches=".+")
class AnalyticsPersistenceTest {
    @TempDir Path journal;

    @Test void replaysAfterRestartAndResolvesLargePayloads() throws Exception {
        String db = "analytics_test_" + UUID.randomUUID().toString().replace("-", "");
        try (var client = MongoClients.create(System.getenv("ANALYTICS_TEST_MONGO_URI"))) {
            try {
                var before = new Analytics(client, db, "p", "a", "r", "e", journal.toString());
                String id = before.begin("acting", new Document("domain", "x".repeat(17 * 1024 * 1024)));
                before.record("acting", id, "GOAL_BUFFERED", new Document(), new Document("status", "BUFFERED"));
                assertEquals(2, before.health().getInteger("pending"));
                Path entry;
                try (var files = Files.list(journal)) { entry = files.sorted().reduce((a,b) -> b).orElseThrow(); }
                String replay = Files.readString(entry);
                var after = new Analytics(client, db, "p", "a", "r", "e", journal.toString());
                after.flush();
                assertNull(after.health().get("storageError"), () -> after.health().toString());
                assertEquals("BUFFERED", after.report("acting", id).getString("status"));
                var event = after.events("acting", id).first();
                assertNotNull(event.getString("payloadRef"));
                assertEquals(17 * 1024 * 1024, after.resolve(event).get("payload", Document.class).getString("domain").length());
                Files.writeString(entry, replay);
                after.flush();
                assertEquals(2, after.events("acting", id).into(new java.util.ArrayList<>()).size());
                assertEquals(0, after.health().getInteger("pending"));
                before.stop();
                after.stop();
            } finally { client.getDatabase(db).drop(); }
        }
    }
}
