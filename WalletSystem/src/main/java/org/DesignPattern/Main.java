package org.DesignPattern;

import org.DesignPattern.entities.ListTrasactionByType;
import org.DesignPattern.entities.Transaction;
import org.DesignPattern.entities.TransactionType;
import org.DesignPattern.entities.WalletService;

import java.math.BigDecimal;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Driver: each scenario prints PASS / FAIL.
 * Repositories are singletons, so every scenario uses its own user IDs.
 * A scenario that crashes is reported as FAIL and the next one still runs.
 */
public class Main {

    private static int passed = 0;
    private static int failed = 0;
    private static final WalletService service = new WalletService();

    interface Scenario { void run() throws Exception; }

    public static void main(String[] args) {
        run("1. Basic flow: top-up 1000, transfer 300", Main::scenarioBasicFlow);
        run("2. Insufficient balance", Main::scenarioInsufficientBalance);
        run("3. Validation", Main::scenarioValidation);
        run("4. Failed transfer must not lose money", Main::scenarioNoMoneyLostOnFailedTransfer);
        run("5. Concurrent random transfers conserve total money", Main::scenarioConcurrentTransfers);
        run("6. Opposite-direction transfers don't deadlock", Main::scenarioNoDeadlock);
        run("7. Transaction history is recorded", Main::scenarioHistory);
        run("8. Filter history by type (ListTrasactionByType)", Main::scenarioFilterByType);
        run("9. History is complete under concurrency", Main::scenarioConcurrentHistory);

        System.out.println("\n========== RESULT: " + passed + " passed, " + failed + " failed ==========");
    }

    // 1. Top up Alice, transfer to Bob, check both balances
    private static void scenarioBasicFlow() {
        service.createUser("alice", "Alice");
        service.createUser("bob", "Bob");
        service.addMoney("alice", bd(1000));
        service.transfer("alice", "bob", bd(300));

        check("alice balance is 700 (got " + bal("alice") + ")", bal("alice").compareTo(bd(700)) == 0);
        check("bob balance is 300 (got " + bal("bob") + ")", bal("bob").compareTo(bd(300)) == 0);
    }

    // 2. Transfer more than the balance -> rejected, nothing changes
    private static void scenarioInsufficientBalance() {
        service.createUser("carol", "Carol");
        service.createUser("dave", "Dave");
        service.addMoney("carol", bd(100));

        expectException("carol sends 500 with balance 100", () -> service.transfer("carol", "dave", bd(500)));
        check("carol still has 100 (got " + bal("carol") + ")", bal("carol").compareTo(bd(100)) == 0);
        check("dave still has 0 (got " + bal("dave") + ")", bal("dave").compareTo(bd(0)) == 0);
    }

    // 3. Invalid inputs must be rejected with a clear exception (not NullPointerException)
    private static void scenarioValidation() {
        service.createUser("erin", "Erin");
        service.createUser("frank", "Frank");
        service.addMoney("erin", bd(500));

        expectException("duplicate user id", () -> service.createUser("erin", "Erin Again"));
        expectException("addMoney with negative amount", () -> service.addMoney("erin", bd(-50)));
        expectException("addMoney with zero amount", () -> service.addMoney("erin", bd(0)));
        expectException("transfer negative amount", () -> service.transfer("erin", "frank", bd(-100)));
        expectException("transfer zero amount", () -> service.transfer("erin", "frank", bd(0)));
        expectException("transfer to self", () -> service.transfer("erin", "erin", bd(10)));
        expectException("addMoney to unknown user", () -> service.addMoney("ghost", bd(10)));
        expectException("getBalance of unknown user", () -> service.getBalance("ghost"));
        check("erin balance still 500 after all rejected ops (got " + bal("erin") + ")",
                bal("erin").compareTo(bd(500)) == 0);
        check("frank balance still 0 (got " + bal("frank") + ")", bal("frank").compareTo(bd(0)) == 0);
    }

    // 4. Transfer to a user that doesn't exist must not debit the sender
    private static void scenarioNoMoneyLostOnFailedTransfer() {
        service.createUser("gina", "Gina");
        service.addMoney("gina", bd(200));

        expectException("transfer to unknown user", () -> service.transfer("gina", "ghost", bd(50)));
        check("gina still has 200 (got " + bal("gina") + ")", bal("gina").compareTo(bd(200)) == 0);
    }

    // 5. Many threads transferring randomly: total money must be conserved, no negative balance
    private static void scenarioConcurrentTransfers() throws Exception {
        String[] ids = {"c1", "c2", "c3"};
        for (String id : ids) {
            service.createUser(id, id);
            service.addMoney(id, bd(1000));
        }

        ExecutorService pool = Executors.newFixedThreadPool(20);
        for (int t = 0; t < 100; t++) {
            pool.submit(() -> {
                Random r = new Random();
                for (int i = 0; i < 100; i++) {
                    String from = ids[r.nextInt(3)];
                    String to = ids[r.nextInt(3)];
                    if (from.equals(to)) continue;
                    try {
                        service.transfer(from, to, bd(1 + r.nextInt(50)));
                    } catch (RuntimeException ignored) {
                        // insufficient balance is expected sometimes
                    }
                }
            });
        }
        pool.shutdown();
        boolean finished = pool.awaitTermination(15, TimeUnit.SECONDS);

        BigDecimal total = BigDecimal.ZERO;
        boolean anyNegative = false;
        for (String id : ids) {
            total = total.add(bal(id));
            if (bal(id).signum() < 0) anyNegative = true;
        }
        check("all 10,000 transfers finished", finished);
        check("total is still 3000 (got " + total + ")", total.compareTo(bd(3000)) == 0);
        check("no negative balance", !anyNegative);
    }

    // 6. A->B and B->A at the same time must not deadlock
    private static void scenarioNoDeadlock() throws Exception {
        service.createUser("x", "X");
        service.createUser("y", "Y");
        service.addMoney("x", bd(100_000));
        service.addMoney("y", bd(100_000));

        ExecutorService pool = Executors.newFixedThreadPool(2);
        pool.submit(() -> { for (int i = 0; i < 1000; i++) service.transfer("x", "y", bd(1)); });
        pool.submit(() -> { for (int i = 0; i < 1000; i++) service.transfer("y", "x", bd(1)); });
        pool.shutdown();
        boolean finished = pool.awaitTermination(10, TimeUnit.SECONDS);

        check("finished within 10s (no deadlock)", finished);
        check("x back to 100000 (got " + bal("x") + ")", bal("x").compareTo(bd(100_000)) == 0);
        check("y back to 100000 (got " + bal("y") + ")", bal("y").compareTo(bd(100_000)) == 0);
        if (!finished) {
            System.out.println("  Deadlocked - exiting");
            System.exit(1);
        }
    }

    // 7. Top-up + 2 transfers -> sender has 3 entries, receiver has 2
    private static void scenarioHistory() {
        service.createUser("h1", "H1");
        service.createUser("h2", "H2");
        service.createUser("h3", "H3");
        service.addMoney("h1", bd(1000));
        service.transfer("h1", "h2", bd(300));
        service.transfer("h1", "h2", bd(200));

        List<Transaction> sender = service.getTrasactions("h1");
        List<Transaction> receiver = service.getTrasactions("h2");
        check("sender history is not null", sender != null);
        check("receiver history is not null", receiver != null);
        if (sender != null && receiver != null) {
            check("sender has 3 entries: top-up + 2 debits (got " + sender.size() + ")", sender.size() == 3);
            check("receiver has 2 credit entries (got " + receiver.size() + ")", receiver.size() == 2);
            check("sender has 2 DEBIT entries", countType(sender, TransactionType.DEBIT) == 2);
            check("sender debits total 500", sumType(sender, TransactionType.DEBIT).compareTo(bd(500)) == 0);
            check("receiver credits total 500", sumType(receiver, TransactionType.CREDIT).compareTo(bd(500)) == 0);
        }

        List<Transaction> nobody = service.getTrasactions("h3");
        check("user with no transactions gets an empty list, not null", nobody != null && nobody.isEmpty());
    }

    // 8. Strategy: only DEBITs, sorted by amount ascending
    private static void scenarioFilterByType() {
        service.createUser("f1", "F1");
        service.createUser("f2", "F2");
        service.addMoney("f1", bd(1000));
        service.transfer("f1", "f2", bd(300));
        service.transfer("f1", "f2", bd(100));
        service.transfer("f1", "f2", bd(200));

        List<Transaction> debits = new ListTrasactionByType(TransactionType.DEBIT).getTrasnactions("f1");
        check("3 DEBIT entries (got " + debits.size() + ")", debits.size() == 3);
        check("all entries are DEBIT", debits.stream().allMatch(t -> t.getType() == TransactionType.DEBIT));
        check("sorted by amount 100, 200, 300 (got " + amounts(debits) + ")",
                amounts(debits).equals(List.of(bd(100), bd(200), bd(300))));
    }

    // 9. 2000 concurrent transfers must produce exactly 2001 entries for ch1 (no lost writes)
    private static void scenarioConcurrentHistory() throws Exception {
        service.createUser("ch1", "CH1");
        service.createUser("ch2", "CH2");
        service.addMoney("ch1", bd(100_000));
        service.addMoney("ch2", bd(100_000));

        ExecutorService pool = Executors.newFixedThreadPool(8);
        for (int t = 0; t < 4; t++) {
            pool.submit(() -> { for (int i = 0; i < 250; i++) service.transfer("ch1", "ch2", bd(1)); });
            pool.submit(() -> { for (int i = 0; i < 250; i++) service.transfer("ch2", "ch1", bd(1)); });
        }
        pool.shutdown();
        pool.awaitTermination(15, TimeUnit.SECONDS);

        List<Transaction> h = service.getTrasactions("ch1");
        int size = h == null ? 0 : h.size();
        // 1 top-up + 1000 debits + 1000 credits
        check("ch1 has exactly 2001 entries (got " + size + ")", size == 2001);
    }

    // ---------------- helpers ----------------

    private static void run(String title, Scenario s) {
        System.out.println("\n---------- " + title + " ----------");
        try {
            s.run();
        } catch (Throwable e) {
            check("scenario crashed: " + e.getClass().getSimpleName() + ": " + e.getMessage(), false);
        }
    }

    private static BigDecimal bd(long v) {
        return BigDecimal.valueOf(v);
    }

    private static BigDecimal bal(String userId) {
        return service.getBalance(userId);
    }

    private static long countType(List<Transaction> list, TransactionType type) {
        return list.stream().filter(t -> t.getType() == type).count();
    }

    private static BigDecimal sumType(List<Transaction> list, TransactionType type) {
        return list.stream().filter(t -> t.getType() == type)
                .map(Transaction::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static List<BigDecimal> amounts(List<Transaction> list) {
        return list.stream().map(Transaction::getAmount).toList();
    }

    private static void expectException(String description, Runnable action) {
        try {
            action.run();
            check(description + " -> should throw, but didn't", false);
        } catch (NullPointerException e) {
            check(description + " -> threw NullPointerException (should be a clear custom exception)", false);
        } catch (RuntimeException e) {
            check(description + " -> threw " + e.getClass().getSimpleName() + ": " + e.getMessage(), true);
        }
    }

    private static void check(String description, boolean ok) {
        if (ok) passed++; else failed++;
        System.out.println((ok ? "  PASS  " : "  FAIL  ") + description);
    }
}
