package com.project.ecommerce.audit;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AuditLogger {
    private static final AuditLogger INSTANCE = new AuditLogger();
    private final List<String> logs = Collections.synchronizedList(new ArrayList<>());
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

    private AuditLogger() {}
    public static AuditLogger getInstance() { return INSTANCE; }

    public void log(String message) {
        String entry = "[" + LocalDateTime.now().format(FMT) + "] " + message;
        logs.add(entry);
    }

    public void printAllLogs() {
        System.out.println("\n========== AUDIT LOG ==========");
        if (logs.isEmpty()) System.out.println("  No logs yet.");
        else logs.forEach(l -> System.out.println("  " + l));
        System.out.println("================================");
    }

    public List<String> getLogs() { return Collections.unmodifiableList(logs); }
}
