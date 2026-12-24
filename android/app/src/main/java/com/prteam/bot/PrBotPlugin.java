package com.prteam.bot;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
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
        // 1. Demander l'exemption d'optimisation de batterie pour tourner en arrière-plan
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PowerManager pm = (PowerManager) getContext().getSystemService(android.content.Context.POWER_SERVICE);
            if (pm != null && !pm.isIgnoringBatteryOptimizations(getContext().getPackageName())) {
                Intent batIntent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                batIntent.setData(Uri.parse("package:" + getContext().getPackageName()));
                batIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                getContext().startActivity(batIntent);
            }
        }

        // 2. Vérifier permission fenêtre flottante (Overlay)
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

        // 3. Démarrer le service moteur + fenêtre flottante OSD
        Intent engineIntent = new Intent(getContext(), BotEngineService.class);
        Intent osdIntent = new Intent(getContext(), OverlayService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getContext().startForegroundService(engineIntent);
            getContext().startForegroundService(osdIntent);
        } else {
            getContext().startService(engineIntent);
            getContext().startService(osdIntent);
        }

        if (BotEngineService.instance != null) {
            BotEngineService.instance.startAutomation();
        } else {
            BotState.isRunning = true;
            BotState.isPaused = false;
        }
        call.resolve();
    }

    @PluginMethod
    public void pauseBot(PluginCall call) {
        if (BotEngineService.instance != null) {
            BotEngineService.instance.pauseAutomation();
        } else {
            BotState.isPaused = !BotState.isPaused;
        }
        call.resolve();
    }

    @PluginMethod
    public void stopBot(PluginCall call) {
        if (BotEngineService.instance != null) {
            BotEngineService.instance.stopAutomation();
        } else {
            BotState.reset();
        }
        getContext().stopService(new Intent(getContext(), OverlayService.class));
        call.resolve();
    }

    @PluginMethod
    public void showBrowser(PluginCall call) {
        String target = call.getString("target", "prsocial");
        if (MainActivity.instance != null) {
            MainActivity.instance.showEmbeddedBrowser(target);
        }
        call.resolve();
    }

    @PluginMethod
    public void hideBrowser(PluginCall call) {
        if (MainActivity.instance != null) {
            MainActivity.instance.hideEmbeddedBrowser();
        }
        call.resolve();
    }

    @PluginMethod
    public void reloadBrowser(PluginCall call) {
        String target = call.getString("target", "prsocial");
        getActivity().runOnUiThread(() -> {
            if (BotEngineService.instance != null) {
                if ("instagram".equals(target) && BotEngineService.instance.instagramWebView != null) {
                    BotEngineService.instance.instagramWebView.reload();
                } else if (BotEngineService.instance.prSocialWebView != null) {
                    BotEngineService.instance.prSocialWebView.reload();
                }
            }
        });
        call.resolve();
    }

    @PluginMethod
    public void getStatus(PluginCall call) {
        JSObject ret = new JSObject();
        ret.put("isRunning", BotState.isRunning);
        ret.put("isPaused", BotState.isPaused);
        ret.put("step", BotState.step);
        ret.put("stepTitle", BotState.stepTitle);
        ret.put("statusFlow", BotState.statusFlow);
        ret.put("currentBalance", BotState.currentBalance);
        ret.put("gainPerHour", BotState.getGainPerHour());
        ret.put("verifiedCount", BotState.verifiedCount);
        ret.put("failedCount", BotState.failedCount);
        ret.put("successRate", BotState.getSuccessRate());
        call.resolve(ret);
    }
}
