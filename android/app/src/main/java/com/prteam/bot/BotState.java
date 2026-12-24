package com.prteam.bot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class BotState {
    public static boolean isRunning = false;
    public static boolean isPaused = false;

    public static int step = 1;
    public static String stepTitle = "En attente";
    public static String target = "pr.social/tasks";
    public static String statusFlow = "Prêt au démarrage";

    public static double earnings = 0.0000;
    public static int verifiedCount = 0;
    public static int attemptCount = 0;
    public static int maxLoops = 50;
    public static int placesTaken = 0;

    public static final List<String> logs = new ArrayList<>();
    private static final SimpleDateFormat timeFmt = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());

    public static synchronized void addLog(String message) {
        String entry = timeFmt.format(new Date()) + " " + message;
        logs.add(0, entry);
        if (logs.size() > 12) {
            logs.remove(logs.size() - 1);
        }
    }

    public static int getSuccessRate() {
        if (attemptCount == 0) return 0;
        return (int) Math.round((verifiedCount * 100.0) / attemptCount);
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
