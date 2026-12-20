package com.ncb.savings;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.core.content.ContextCompat;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialException;

import com.google.android.libraries.identity.googleid.GetGoogleIdOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;
import com.google.firebase.firestore.SetOptions;

import org.json.JSONObject;

import java.time.LocalDate;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class MainActivity extends Activity {
    private static final String PAGE = "file:///android_asset/index.html";
    private static final int NOTIFICATION_PERMISSION_REQUEST = 2401;

    private WebView web;
    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private CredentialManager credentialManager;
    private ListenerRegistration listener;
    private String activeUid;
    private boolean credentialRequestRunning;
    private int generation;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        credentialManager = CredentialManager.create(this);
        FirebaseApp app = FirebaseApp.initializeApp(this);
        if (app != null) {
            auth = FirebaseAuth.getInstance();
            db = FirebaseFirestore.getInstance();
        }

        NotificationScheduler.createChannel(this);
        getWindow().setStatusBarColor(Color.rgb(8, 5, 16));
        getWindow().setNavigationBarColor(Color.rgb(23, 13, 43));
        // This app never needs remote WebView inspection; keep it disabled in every build.
        WebView.setWebContentsDebuggingEnabled(false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WebView.startSafeBrowsing(this, ignored -> { });
        }

        web = new WebView(this);
        web.setBackgroundColor(Color.rgb(8, 5, 16));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            web.setOnApplyWindowInsetsListener((view, insets) -> {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                return insets;
            });
        } else {
            web.setFitsSystemWindows(true);
        }

        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setAllowFileAccessFromFileURLs(false);
        settings.setAllowUniversalAccessFromFileURLs(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setSupportMultipleWindows(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setMediaPlaybackRequiresUserGesture(true);
        settings.setSaveFormData(false);

        web.addJavascriptInterface(new Bridge(), "Android");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return !PAGE.equals(request.getUrl().toString());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return !PAGE.equals(url);
            }
        });
        setContentView(web);
        web.loadUrl(PAGE);
    }

    private boolean configured() {
        return auth != null && db != null
                && getResources().getIdentifier("default_web_client_id", "string", getPackageName()) != 0;
    }

    private void send(String function, String arguments) {
        if (web != null) {
            web.evaluateJavascript("window." + function + "(" + arguments + ");", null);
        }
    }

    private void error(String message) {
        send("ncbError", JSONObject.quote(message));
    }

    private void writeError(String message) {
        send("ncbWriteError", JSONObject.quote(message));
    }

    private void detach() {
        generation++;
        if (listener != null) {
            listener.remove();
            listener = null;
        }
        activeUid = null;
    }

    private void onWebReady() {
        if (configured() && auth.getCurrentUser() != null) {
            attach(auth.getCurrentUser());
        } else {
            send("ncbLogin", String.valueOf(configured()));
        }
    }

    private void requestGoogleCredential(boolean deletingAccount) {
        if (!configured()) {
            error("Firebase project setup is required for Google sign-in.");
            return;
        }
        if (credentialRequestRunning) {
            return;
        }
        if (deletingAccount && auth.getCurrentUser() == null) {
            error("Sign in again before deleting your account.");
            return;
        }

        credentialRequestRunning = true;
        int clientId = getResources().getIdentifier("default_web_client_id", "string", getPackageName());
        GetGoogleIdOption option = new GetGoogleIdOption.Builder()
                .setServerClientId(getString(clientId))
                .setFilterByAuthorizedAccounts(deletingAccount)
                .setAutoSelectEnabled(false)
                .build();
        GetCredentialRequest request = new GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build();
        final int token = generation;
        credentialManager.getCredentialAsync(
                this,
                request,
                new CancellationSignal(),
                ContextCompat.getMainExecutor(this),
                new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                    @Override
                    public void onResult(GetCredentialResponse result) {
                        if (token != generation) {
                            credentialRequestRunning = false;
                            return;
                        }
                        exchange(result.getCredential(), token, deletingAccount);
                    }

                    @Override
                    public void onError(GetCredentialException exception) {
                        credentialRequestRunning = false;
                        if (token == generation) {
                            error(deletingAccount
                                    ? "Account deletion was cancelled. No data was deleted."
                                    : "Google sign-in was not completed. Please try again.");
                        }
                    }
                });
    }

    private void exchange(Credential credential, int token, boolean deletingAccount) {
        if (!(credential instanceof CustomCredential)
                || !GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(credential.getType())) {
            credentialRequestRunning = false;
            error("Google account credential was not available.");
            return;
        }
        try {
            GoogleIdTokenCredential google = GoogleIdTokenCredential.createFrom(
                    ((CustomCredential) credential).getData());
            AuthCredential firebaseCredential = GoogleAuthProvider.getCredential(google.getIdToken(), null);
            if (deletingAccount) {
                FirebaseUser current = auth.getCurrentUser();
                if (current == null) {
                    credentialRequestRunning = false;
                    error("Your session ended. Sign in and try account deletion again.");
                    return;
                }
                current.reauthenticate(firebaseCredential).addOnCompleteListener(this, task -> {
                    credentialRequestRunning = false;
                    if (token != generation) {
                        return;
                    }
                    if (task.isSuccessful()) {
                        deleteAccountData(current, token);
                    } else {
                        error("Re-authentication failed. No account data was deleted.");
                    }
                });
                return;
            }

            auth.signInWithCredential(firebaseCredential).addOnCompleteListener(this, task -> {
                credentialRequestRunning = false;
                if (token != generation) {
                    if (task.isSuccessful()) {
                        auth.signOut();
                    }
                    return;
                }
                if (task.isSuccessful() && auth.getCurrentUser() != null) {
                    attach(auth.getCurrentUser());
                } else {
                    error("Sign-in failed. Check your internet connection and Firebase configuration.");
                }
            });
        } catch (Exception exception) {
            credentialRequestRunning = false;
            error("Could not read the Google credential.");
        }
    }

    private Map<String, Object> defaultPreferences() {
        Map<String, Object> preferences = new HashMap<>();
        preferences.put("dailyReminder", false);
        preferences.put("reminderHour", 20L);
        preferences.put("milestoneNotifications", true);
        return preferences;
    }

    private Map<String, Object> profile(FirebaseUser user) {
        Map<String, Object> profile = new HashMap<>();
        profile.put("displayName", user.getDisplayName() == null ? "" : user.getDisplayName());
        profile.put("email", user.getEmail() == null ? "" : user.getEmail());
        return profile;
    }

    private void attach(FirebaseUser user) {
        detach();
        activeUid = user.getUid();
        final String uid = activeUid;
        final int token = generation;
        try {
            JSONObject account = new JSONObject();
            account.put("name", user.getDisplayName() == null ? "" : user.getDisplayName());
            account.put("email", user.getEmail() == null ? "" : user.getEmail());
            send("ncbAccount", account.toString());
        } catch (Exception exception) {
            error("Could not open user profile.");
            return;
        }

        DocumentReference ref = db.collection("users").document(uid);
        listener = ref.addSnapshotListener(MetadataChanges.INCLUDE, (snapshot, exception) -> {
            if (token != generation || !uid.equals(activeUid)) {
                return;
            }
            if (exception != null) {
                writeError("Cannot read your savings. Check your connection and database rules.");
                return;
            }
            if (snapshot == null) {
                return;
            }
            if (!snapshot.exists()) {
                if (snapshot.getMetadata().isFromCache()) {
                    writeError("Connect to the internet to initialize this account.");
                    return;
                }
                Map<String, Object> initial = new HashMap<>();
                initial.put("startDate", LocalDate.now().toString());
                initial.put("days", new HashMap<String, Boolean>());
                initial.put("preferences", defaultPreferences());
                initial.put("profile", profile(user));
                ref.set(initial).addOnFailureListener(error -> {
                    if (token == generation) {
                        writeError("Could not initialize your savings account.");
                    }
                });
                return;
            }

            try {
                JSONObject data = new JSONObject();
                String startDate = snapshot.getString("startDate");
                data.put("startDate", startDate == null ? LocalDate.now().toString() : startDate);

                JSONObject days = new JSONObject();
                Object rawDays = snapshot.get("days");
                if (rawDays instanceof Map) {
                    Map<?, ?> map = (Map<?, ?>) rawDays;
                    for (Map.Entry<?, ?> entry : map.entrySet()) {
                        String key = String.valueOf(entry.getKey());
                        if (key.matches("d([1-9]|[1-9][0-9]|100)")
                                && Boolean.TRUE.equals(entry.getValue())) {
                            days.put(key, true);
                        }
                    }
                }
                data.put("days", days);

                boolean dailyReminder = false;
                int reminderHour = 20;
                boolean milestoneNotifications = true;
                Object rawPreferences = snapshot.get("preferences");
                if (rawPreferences instanceof Map) {
                    Map<?, ?> preferences = (Map<?, ?>) rawPreferences;
                    dailyReminder = Boolean.TRUE.equals(preferences.get("dailyReminder"));
                    Object hour = preferences.get("reminderHour");
                    if (hour instanceof Number) {
                        reminderHour = Math.max(0, Math.min(23, ((Number) hour).intValue()));
                    }
                    milestoneNotifications = !Boolean.FALSE.equals(
                            preferences.get("milestoneNotifications"));
                }
                JSONObject preferencesJson = new JSONObject();
                preferencesJson.put("dailyReminder", dailyReminder);
                preferencesJson.put("reminderHour", reminderHour);
                preferencesJson.put("milestoneNotifications", milestoneNotifications);
                data.put("preferences", preferencesJson);

                NotificationScheduler.applyPreferences(
                        this, uid, dailyReminder, reminderHour, milestoneNotifications);
                send("ncbData", data + "," + snapshot.getMetadata().hasPendingWrites()
                        + "," + snapshot.getMetadata().isFromCache());

                Map<String, Object> missing = new HashMap<>();
                if (!snapshot.contains("preferences")) {
                    missing.put("preferences", defaultPreferences());
                }
                if (!snapshot.contains("profile")) {
                    missing.put("profile", profile(user));
                }
                if (!missing.isEmpty() && !snapshot.getMetadata().isFromCache()) {
                    ref.set(missing, SetOptions.merge());
                }
            } catch (Exception readError) {
                writeError("Could not read your savings data.");
            }
        });
    }

    private DocumentReference accountRef() {
        if (auth == null || activeUid == null || auth.getCurrentUser() == null
                || !activeUid.equals(auth.getCurrentUser().getUid())) {
            return null;
        }
        return db.collection("users").document(activeUid);
    }

    private boolean validDate(String date) {
        try {
            return date != null && date.matches("\\d{4}-\\d{2}-\\d{2}")
                    && LocalDate.parse(date).toString().equals(date);
        } catch (Exception exception) {
            return false;
        }
    }

    private void signOut(boolean toLogin) {
        NotificationScheduler.cancelDaily(this);
        detach();
        if (auth != null) {
            auth.signOut();
        }
        if (toLogin) {
            send("ncbLogin", String.valueOf(configured()));
        }
    }

    private void deleteAccountData(FirebaseUser user, int token) {
        String uid = user.getUid();
        db.collection("users").document(uid).delete().addOnCompleteListener(this, dataTask -> {
            if (token != generation || !uid.equals(activeUid)) {
                return;
            }
            if (!dataTask.isSuccessful()) {
                error("Could not delete your savings data. Your account was kept unchanged.");
                return;
            }
            user.delete().addOnCompleteListener(this, authTask -> {
                if (token != generation) {
                    return;
                }
                if (authTask.isSuccessful()) {
                    NotificationScheduler.clearAccount(this, uid);
                    detach();
                    send("ncbAccountDeleted", "");
                } else {
                    error("Savings data was deleted, but Firebase could not close the sign-in account. Sign in again to retry.");
                }
            });
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == NOTIFICATION_PERMISSION_REQUEST) {
            boolean granted = grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            send("ncbNotificationPermission", String.valueOf(granted));
        }
    }

    private final class Bridge {
        @JavascriptInterface
        public void webReady() {
            runOnUiThread(MainActivity.this::onWebReady);
        }

        @JavascriptInterface
        public void signIn() {
            runOnUiThread(() -> requestGoogleCredential(false));
        }

        @JavascriptInterface
        public void signOut() {
            runOnUiThread(() -> MainActivity.this.signOut(true));
        }

        @JavascriptInterface
        public void enterDemo() {
            runOnUiThread(() -> MainActivity.this.signOut(false));
        }

        @JavascriptInterface
        public void setDay(int day, boolean complete, int completedCount) {
            runOnUiThread(() -> {
                DocumentReference ref = accountRef();
                if (ref == null || day < 1 || day > 100
                        || completedCount < 0 || completedCount > 100) {
                    return;
                }
                int token = generation;
                Object value = complete ? true : FieldValue.delete();
                ref.update("days.d" + day, value).addOnSuccessListener(ignored -> {
                    if (token == generation && complete) {
                        NotificationScheduler.notifyMilestone(
                                MainActivity.this, activeUid, completedCount);
                    }
                }).addOnFailureListener(error -> {
                    if (token == generation) {
                        writeError("Save failed. Check your connection or database permissions.");
                    }
                });
            });
        }

        @JavascriptInterface
        public void setStartDate(String date) {
            runOnUiThread(() -> {
                DocumentReference ref = accountRef();
                if (ref == null || !validDate(date)) {
                    return;
                }
                int token = generation;
                ref.set(Collections.singletonMap("startDate", date), SetOptions.merge())
                        .addOnFailureListener(error -> {
                            if (token == generation) {
                                writeError("Could not update the start date.");
                            }
                        });
            });
        }

        @JavascriptInterface
        public void resetChallenge(String date) {
            runOnUiThread(() -> {
                DocumentReference ref = accountRef();
                if (ref == null || !validDate(date)) {
                    return;
                }
                int token = generation;
                Map<String, Object> fresh = new HashMap<>();
                fresh.put("startDate", date);
                fresh.put("days", new HashMap<String, Boolean>());
                ref.set(fresh, SetOptions.merge()).addOnSuccessListener(ignored ->
                        NotificationScheduler.clearMilestones(MainActivity.this, activeUid))
                        .addOnFailureListener(error -> {
                            if (token == generation) {
                                writeError("Could not reset the challenge.");
                            }
                        });
            });
        }

        @JavascriptInterface
        public void setNotificationPreferences(boolean daily, int hour, boolean milestones) {
            runOnUiThread(() -> {
                if (hour < 0 || hour > 23) {
                    return;
                }
                String owner = activeUid == null ? "demo" : activeUid;
                NotificationScheduler.applyPreferences(
                        MainActivity.this, owner, daily, hour, milestones);
                if (daily && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                        && ContextCompat.checkSelfPermission(MainActivity.this,
                        Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(
                            new String[]{Manifest.permission.POST_NOTIFICATIONS},
                            NOTIFICATION_PERMISSION_REQUEST);
                }

                DocumentReference ref = accountRef();
                if (ref != null) {
                    Map<String, Object> preferences = new HashMap<>();
                    preferences.put("dailyReminder", daily);
                    preferences.put("reminderHour", (long) hour);
                    preferences.put("milestoneNotifications", milestones);
                    ref.set(Collections.singletonMap("preferences", preferences), SetOptions.merge())
                            .addOnFailureListener(error -> writeError(
                                    "Could not sync notification preferences."));
                }
            });
        }

        @JavascriptInterface
        public void deleteAccount() {
            runOnUiThread(() -> requestGoogleCredential(true));
        }
    }

    @Override
    protected void onDestroy() {
        detach();
        if (web != null) {
            web.removeJavascriptInterface("Android");
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }
}
