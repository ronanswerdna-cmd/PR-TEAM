package com.prteam.bot;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

@CapacitorPlugin(name = "PrBot")
public class PrBotPlugin extends Plugin {

    @PluginMethod
    public void startBot(PluginCall call) {
        // 1. Vérifier permission fenêtre flottante (Overlay)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(getContext())) {
            Intent intent = new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getContext().getPackageName())
            );
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(intent);
            call.reject("PERMISSION_OVERLAY_REQUIRED");
            return;
        }

        // 2. Vérifier si le Service d'Accessibilité est activé
        if (PrBotAccessibilityService.instance == null) {
            Intent intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(intent);
            call.reject("PERMISSION_ACCESSIBILITY_REQUIRED");
            return;
        }

        // 3. Démarrer l'OSD flottant et lancer Brave
        BotState.isRunning = true;
        BotState.isPaused = false;
        Intent osdIntent = new Intent(getContext(), OverlayService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getContext().startForegroundService(osdIntent);
        } else {
            getContext().startService(osdIntent);
        }

        PrBotAccessibilityService.instance.launchBraveTasks();
        call.resolve();
    }

    @PluginMethod
    public void stopBot(PluginCall call) {
        BotState.reset();
        getContext().stopService(new Intent(getContext(), OverlayService.class));
        call.resolve();
    }

    @PluginMethod
    public void getStatus(PluginCall call) {
        JSObject ret = new JSObject();
        ret.put("isRunning", BotState.isRunning);
        ret.put("isPaused", BotState.isPaused);
        ret.put("step", BotState.step);
        ret.put("stepTitle", BotState.stepTitle);
        ret.put("earnings", BotState.earnings);
        ret.put("verifiedCount", BotState.verifiedCount);
        ret.put("placesTaken", BotState.placesTaken);
        ret.put("successRate", BotState.getSuccessRate());
        call.resolve(ret);
    }
}
