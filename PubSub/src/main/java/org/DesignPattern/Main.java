package org.DesignPattern;

import org.DesignPattern.core.Publisher;
import org.DesignPattern.entity.Message;
import org.DesignPattern.subscriber.ISubscriber;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Driver: each scenario prints PASS / FAIL so you can see what works.
 * Uses separate topic names per scenario because PubSubService is a singleton.
 */
public class Main {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        ConcurrentHashMap<String, String> map = new ConcurrentHashMap<>();
        map.computeIfAbsent("1", k-> String.valueOf(new ArrayList<>()))
        PubSubService service = PubSubService.getInstance();

        scenarioFanOut(service);
        scenarioSlowSubscriber(service);
        scenarioLateSubscriber(service);
        scenarioDuplicateTopic(service);
        scenarioUnknownTopic();

        // TODO: enable these once the features exist
        // scenarioResetOffset(service);     // needs service.resetOffset(topic, subId, offset)
        // scenarioRetry(service);           // needs RetryPolicy + subscriber that throws
        // scenarioDeadLetter(service);      // needs DLQ after max retries
        // scenarioUnsubscribe(service);     // needs service.unsubscribe(topic, subId)

        System.out.println("\n========== RESULT: " + passed + " passed, " + failed + " failed ==========");
        System.exit(0);   // worker threads are non-daemon; force exit until you add shutdown()
    }

    // 1. Two publishers publish concurrently, two subscribers each get ALL 10 messages, in order
    private static void scenarioFanOut(PubSubService service) throws Exception {
        header("1. Fan-out: 2 publishers x 5 msgs, 2 subscribers");
        service.createTopic("orders");
        RecordingSubscriber s1 = new RecordingSubscriber("email", 0);
        RecordingSubscriber s2 = new RecordingSubscriber("billing", 0);
        service.subscribe("orders", s1);
        service.subscribe("orders", s2);

        Publisher p1 = new Publisher("p1");
        Publisher p2 = new Publisher("p2");
        Thread t1 = new Thread(() -> { for (int i = 0; i < 5; i++) p1.publish("orders", "p1-" + i); });
        Thread t2 = new Thread(() -> { for (int i = 0; i < 5; i++) p2.publish("orders", "p2-" + i); });
        t1.start(); t2.start();
        t1.join();  t2.join();

        Thread.sleep(1000);
        check("email received 10 messages (got " + s1.count() + ")", s1.count() == 10);
        check("billing received 10 messages (got " + s2.count() + ")", s2.count() == 10);
        check("email: per-publisher order preserved", s1.inOrderFor("p1-") && s1.inOrderFor("p2-"));
        check("both subscribers saw the same order", s1.received().equals(s2.received()));
    }

    // 2. A slow subscriber must not block the publisher or the fast subscriber
    private static void scenarioSlowSubscriber(PubSubService service) throws Exception {
        header("2. Slow subscriber doesn't block others");
        service.createTopic("payments");
        RecordingSubscriber fast = new RecordingSubscriber("fast", 0);
        RecordingSubscriber slow = new RecordingSubscriber("slow", 300);
        service.subscribe("payments", fast);
        service.subscribe("payments", slow);

        Publisher p = new Publisher("p");
        long start = System.currentTimeMillis();
        for (int i = 0; i < 5; i++) p.publish("payments", "pay-" + i);
        long publishMs = System.currentTimeMillis() - start;

        Thread.sleep(400);
        check("publishing took < 100ms (took " + publishMs + "ms)", publishMs < 100);
        check("fast finished all 5 while slow still working (fast=" + fast.count()
                + ", slow=" + slow.count() + ")", fast.count() == 5 && slow.count() < 5);
        Thread.sleep(1500);
        check("slow eventually got all 5 (got " + slow.count() + ")", slow.count() == 5);
    }

    // 3. A subscriber that joins later starts from offset 0 and gets old messages
    private static void scenarioLateSubscriber(PubSubService service) throws Exception {
        header("3. Late subscriber replays from offset 0");
        service.createTopic("logs");
        Publisher p = new Publisher("p");
        for (int i = 0; i < 3; i++) p.publish("logs", "log-" + i);

        RecordingSubscriber late = new RecordingSubscriber("late", 0);
        service.subscribe("logs", late);
        Thread.sleep(500);
        check("late subscriber got 3 old messages (got " + late.count() + ")", late.count() == 3);

        p.publish("logs", "log-3");
        Thread.sleep(300);
        check("late subscriber got the new message too (got " + late.count() + ")", late.count() == 4);
    }

    // 4. Creating the same topic twice must fail
    private static void scenarioDuplicateTopic(PubSubService service) {
        header("4. Duplicate topic rejected");
        service.createTopic("dup");
        try {
            service.createTopic("dup");
            check("second createTopic(\"dup\") threw an exception", false);
        } catch (RuntimeException e) {
            check("second createTopic(\"dup\") threw " + e.getClass().getSimpleName(), true);
        }
    }

    // 5. Publishing to a topic that doesn't exist must fail with a clear exception (not NPE)
    private static void scenarioUnknownTopic() {
        header("5. Publish to unknown topic rejected");
        try {
            new Publisher("p").publish("does-not-exist", "hi");
            check("publish to unknown topic threw an exception", false);
        } catch (NullPointerException e) {
            check("threw a clear exception, not NullPointerException", false);
        } catch (RuntimeException e) {
            check("threw " + e.getClass().getSimpleName() + ": " + e.getMessage(), true);
        }
    }

    // ---------------- helpers ----------------

    /** Records every payload it consumes; optional delay simulates a slow subscriber. */
    static class RecordingSubscriber implements ISubscriber {
        private final String name;
        private final long delayMs;
        private final List<String> received = Collections.synchronizedList(new ArrayList<>());

        RecordingSubscriber(String name, long delayMs) {
            this.name = name;
            this.delayMs = delayMs;
        }

        @Override
        public void consume(Message msg) {
            if (delayMs > 0) {
                try { Thread.sleep(delayMs); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            }
            received.add(msg.getMessage());
            System.out.println("   [" + name + "] consumed " + msg.getMessage()
                    + "  (thread: " + Thread.currentThread().getName() + ")");
        }

        int count() { return received.size(); }

        List<String> received() {
            synchronized (received) { return new ArrayList<>(received); }
        }

        /** Messages from one publisher (prefix) must arrive as 0,1,2,... */
        boolean inOrderFor(String prefix) {
            int expected = 0;
            for (String s : received()) {
                if (s.startsWith(prefix)) {
                    if (!s.equals(prefix + expected)) return false;
                    expected++;
                }
            }
            return true;
        }
    }

    private static void header(String title) {
        System.out.println("\n---------- " + title + " ----------");
    }

    private static void check(String description, boolean ok) {
        if (ok) passed++; else failed++;
        System.out.println((ok ? "  PASS  " : "  FAIL  ") + description);
    }
}
