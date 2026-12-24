package com.prteam.bot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class BotState {
    public static boolean isRunning = false;
    public static boolean isPaused = false;
    public static boolean dataSaverEnabled = true;

    public static int step = 1;
    public static String stepTitle = "En attente";
    public static String target = "pr.social/tasks";
    public static String statusFlow = "Prêt au démarrage";

    public static double currentBalance = 0.00;
    public static double sessionStartBalance = 0.00;
    public static long sessionStartTime = 0L;

    public static int verifiedCount = 0;
    public static int failedCount = 0;
    public static int maxLoops = 50;

    public static final List<String> logs = new ArrayList<>();
    private static final SimpleDateFormat timeFmt = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());

    public static synchronized void addLog(String message) {
        String entry = timeFmt.format(new Date()) + " " + message;
        logs.add(0, entry);
        if (logs.size() > 25) {
            logs.remove(logs.size() - 1);
        }
    }

    public static int getSuccessRate() {
        int total = verifiedCount + failedCount;
        if (total == 0) return 0;
        return (int) Math.round((verifiedCount * 100.0) / total);
    }

    public static double getGainPerHour() {
        if (sessionStartTime == 0L || sessionStartBalance <= 0.0) return 0.0;
        double hours = (System.currentTimeMillis() - sessionStartTime) / 3600000.0;
        if (hours < 0.01) return 0.0;
        double diff = currentBalance - sessionStartBalance;
        return diff > 0 ? diff / hours : 0.0;
    }

    public static void reset() {
        isRunning = false;
        isPaused = false;
        step = 1;
        stepTitle = "En attente";
        target = "pr.social/tasks";
        statusFlow = "Automatisation arrêtée.";
        addLog("[SYS] Automatisation arrêtée.");
    }
}
