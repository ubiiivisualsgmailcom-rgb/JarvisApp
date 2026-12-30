package com.ubaid.jarvis;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.hardware.camera2.CameraManager;
import android.net.Uri;
import android.os.*;
import android.provider.ContactsContract;
import android.speech.*;
import android.speech.tts.TextToSpeech;
import android.widget.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.*;

public class MainActivity extends Activity implements RecognitionListener {
    TextView status;
    SpeechRecognizer speech;
    TextToSpeech tts;
    boolean torchOn = false;
    Map<String, String> contacts = new HashMap<>();
    Map<String, String> apps = new HashMap<>();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setPadding(40, 60, 40, 40);
        status = new TextView(this);
        status.setTextSize(20f);
        status.setText("JARVIS Booting...");
        ll.addView(status);
        setContentView(ll);

        apps.put("whatsapp", "com.whatsapp");
        apps.put("youtube", "com.google.android.youtube");
        apps.put("chrome", "com.android.chrome");
        apps.put("instagram", "com.instagram.android");
        apps.put("telegram", "org.telegram.messenger");
        apps.put("spotify", "com.spotify.music");
        apps.put("camera", "com.android.camera");
        apps.put("settings", "com.android.settings");
        apps.put("gallery", "com.miui.gallery");
        apps.put("deepseek", "com.deepseek.chat");

        requestPermissions(new String[]{
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.CAMERA,
            Manifest.permission.CALL_PHONE,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.SEND_SMS,
            Manifest.permission.POST_NOTIFICATIONS
        }, 100);

        contacts = loadContacts();
        tts = new TextToSpeech(this, st -> {
            if (st == TextToSpeech.SUCCESS) {
                tts.setLanguage(Locale.UK);
                speak("Jarvis online, Boss Ubaid.");
            }
        });
        startForegroundService(new Intent(this, JarvisService.class));
    }

    void initSpeech() {
        speech = SpeechRecognizer.createSpeechRecognizer(this);
        speech.setRecognitionListener(this);
    }

    void startListening() {
        if (speech == null) initSpeech();
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN");
        speech.startListening(i);
        runOnUiThread(() -> status.setText("Listening..."));
    }

    void speak(String raw) {
        runOnUiThread(() -> status.setText("JARVIS: " + raw));
        String t = raw.replaceAll("(?i)\\bUbaid\\b", "Oo-bayd");
        if (tts != null) tts.speak(t, TextToSpeech.QUEUE_FLUSH, null, "j");
    }

    @Override public void onResults(Bundle b) {
        ArrayList<String> list = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (list == null || list.isEmpty()) { startListening(); return; }
        String text = list.get(0);
        runOnUiThread(() -> status.setText("YOU: " + text));
        handle(text);
    }

    void handle(String text) {
        String low = text.toLowerCase();
        if (low.contains("open ")) {
            String target = text.substring(low.indexOf("open ") + 5).trim();
            openApp(target);
        } else if (low.contains("torch") || low.contains("flashlight")) {
            toggleTorch(low.contains("off"));
        } else if (low.contains("call ")) {
            String name = text.substring(low.indexOf("call ") + 5).trim();
            callContact(name);
        } else if (low.contains("battery")) {
            speak("Battery is at " + batteryPct() + " percent.");
            startListening();
        } else if (low.contains("who am i") || low.contains("my name")) {
            speak("You are my Boss, Ubaid.");
            startListening();
        } else if (low.contains("exit") || low.contains("stop")) {
            speak("Shutting down.");
        } else {
            askOllama(text);
        }
    }

    void openApp(String name) {
        String pkg = null;
        for (Map.Entry<String, String> e : apps.entrySet()) {
            if (name.toLowerCase().contains(e.getKey())) { pkg = e.getValue(); break; }
        }
        if (pkg == null) { speak("App not in list."); startListening(); return; }
        Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
        if (i != null) {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            speak("Opening " + name + ".");
        } else {
            speak(name + " is not installed.");
        }
        new Handler(Looper.getMainLooper()).postDelayed(this::startListening, 1500);
    }

    void toggleTorch(boolean off) {
        try {
            CameraManager cm = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
            String id = cm.getCameraIdList()[0];
            torchOn = !off;
            cm.setTorchMode(id, torchOn);
            speak("Torch " + (torchOn ? "on" : "off") + ".");
        } catch (Exception e) { speak("Torch error."); }
        startListening();
    }

    void callContact(String name) {
        String num = null;
        for (Map.Entry<String, String> e : contacts.entrySet()) {
            if (e.getKey().toLowerCase().contains(name.toLowerCase())) { num = e.getValue(); break; }
        }
        if (num != null) {
            startActivity(new Intent(Intent.ACTION_CALL, Uri.parse("tel:" + num)));
            speak("Calling " + name + ".");
        } else speak("Contact not found.");
        new Handler(Looper.getMainLooper()).postDelayed(this::startListening, 2000);
    }

    void askOllama(String prompt) {
        new Thread(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL("http://127.0.0.1:11434/api/generate").openConnection();
                c.setRequestMethod("POST");
                c.setDoOutput(true);
                String safe = prompt.replace("\"", " ");
                String body = "{\"model\":\"qwen2.5:1.5b\",\"prompt\":\"You are JARVIS for Boss Ubaid. Reply in 1 short sentence: " + safe + "\",\"stream\":false}";
                c.getOutputStream().write(body.getBytes());
                BufferedReader br = new BufferedReader(new InputStreamReader(c.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
                String resp = sb.toString();
                String ans = "No response";
                int idx = resp.indexOf("\"response\":\"");
                if (idx >= 0) {
                    int s = idx + 12;
                    int e = resp.indexOf("\"", s);
                    if (e > s) ans = resp.substring(s, e).replace("\\n", " ");
                }
                speak(ans);
            } catch (Exception ex) {
                speak("Brain offline. Start ollama serve.");
            }
            new Handler(Looper.getMainLooper()).postDelayed(this::startListening, 1200);
        }).start();
    }

    Map<String, String> loadContacts() {
        Map<String, String> m = new HashMap<>();
        try {
            android.database.Cursor c = getContentResolver().query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI, null, null, null, null);
            if (c != null) {
                while (c.moveToNext()) {
                    String n = c.getString(c.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME));
                    String p = c.getString(c.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER));
                    if (n != null && p != null) m.put(n, p);
                }
                c.close();
            }
        } catch (Exception ignored) {}
        return m;
    }

    int batteryPct() {
        BatteryManager bm = (BatteryManager) getSystemService(BATTERY_SERVICE);
        return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
    }


    @Override public void onRequestPermissionsResult(int req, String[] perms, int[] res) {
        super.onRequestPermissionsResult(req, perms, res);
        initSpeech();
        startListening();
    }

    @Override public void onReadyForSpeech(Bundle p) {}
    @Override public void onBeginningOfSpeech() {}
    @Override public void onRmsChanged(float r) {}
    @Override public void onBufferReceived(byte[] b) {}
    @Override public void onEndOfSpeech() {}
    @Override public void onError(int e) { new Handler(Looper.getMainLooper()).postDelayed(this::startListening, 1000); }
    @Override public void onPartialResults(Bundle b) {}
    @Override public void onEvent(int e, Bundle b) {}
}
