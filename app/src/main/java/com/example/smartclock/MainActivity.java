package com.example.smartclock;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.AlarmManager;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothServerSocket;
import android.bluetooth.BluetoothSocket;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.util.Log;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;

public class MainActivity extends AppCompatActivity {

    private final UUID MY_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
    private final String REDMI_ADDRESS = "74:F2:FA:3A:78:9A";
    private final int NOTIF_ID = 101;

    private BluetoothServerSocket serverSocket;
    private boolean isBluetoothConnected = false;
    private int colorIndex = 0;
    private final int[] themeColors = {
            Color.parseColor("#E0E0E0"), Color.parseColor("#FFC0CB"),
            Color.parseColor("#00BFFF"), Color.parseColor("#00FF88"),
            Color.parseColor("#FFD700"), Color.parseColor("#FF0000")
    };
    private int activeColor = themeColors[0];
    private float currentBrightness = 0.6f;
    private boolean isFocusMode = false;
    private boolean isAnimatingPulse = false;

    private TextView timeText, dateText, alarmText;
    private ImageView wifiIcon, batteryIcon, alarmIcon;
    private View rootLayout, alarmLayout, statusDot;
    private GestureDetector gestureDetector;
    private ObjectAnimator currentAnim;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Handler focusHandler = new Handler(Looper.getMainLooper());
    private Runnable focusRunnable;

    private final Runnable updateRunnable = new Runnable() {
        @Override
        public void run() {
            updateUI();
            handler.postDelayed(this, 1000);
        }
    };

    private final BroadcastReceiver dubyReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            startDoublePulse();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        setContentView(R.layout.activity_main);

        rootLayout = findViewById(R.id.rootLayout);
        timeText = findViewById(R.id.timeText);
        dateText = findViewById(R.id.dateText);
        wifiIcon = findViewById(R.id.wifiIcon);
        batteryIcon = findViewById(R.id.batteryIcon);
        alarmIcon = findViewById(R.id.alarmIcon);
        alarmLayout = findViewById(R.id.alarmLayout);
        alarmText = findViewById(R.id.alarmText);
        statusDot = findViewById(R.id.statusDot);IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_POWER_CONNECTED);
        filter.addAction(Intent.ACTION_POWER_DISCONNECTED);
        filter.addAction(WifiManager.NETWORK_STATE_CHANGED_ACTION);
        registerReceiver(dubyReceiver, filter);

        setupGestures();
        handler.post(updateRunnable);
        startBluetoothServer();
    }

    private void setupGestures() {
        gestureDetector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float vX, float vY) {
                if (Math.abs(e1.getX() - e2.getX()) > 100) {
                    colorIndex = (colorIndex + 1) % themeColors.length;
                    activeColor = themeColors[colorIndex];
                    updateUI();
                    return true;
                }
                return false;
            }

            @Override
            public boolean onScroll(MotionEvent e1, MotionEvent e2, float dX, float dY) {
                if (e1 != null && e1.getX() < rootLayout.getWidth() * 0.3) {
                    currentBrightness += (dY / rootLayout.getHeight());
                    currentBrightness = Math.max(0.05f, Math.min(1.0f, currentBrightness));
                    setBrightness(currentBrightness);
                    return true;
                }
                return false;
            }
        });

        focusRunnable = () -> setFocusMode(true);
        rootLayout.setOnTouchListener((v, event) -> {
            if (isFocusMode) setFocusMode(false);
            focusHandler.removeCallbacks(focusRunnable);
            focusHandler.postDelayed(focusRunnable, 15000);
            return gestureDetector.onTouchEvent(event);
        });
    }

    private void setFocusMode(boolean enable) {
        isFocusMode = enable;
        float alpha = enable ? 0f : 1f;
        float scale = enable ? 1.6f : 1.0f;
        if (timeText != null) {
            timeText.animate().scaleX(scale).scaleY(scale).setDuration(1000).start();
        }
        if (dateText != null) dateText.animate().alpha(alpha).setDuration(1000).start();
        if (wifiIcon != null) wifiIcon.animate().alpha(alpha).setDuration(1000).start();
        if (batteryIcon != null) batteryIcon.animate().alpha(alpha).setDuration(1000).start();
        if (alarmLayout != null) alarmLayout.animate().alpha(alpha).setDuration(1000).start();
    }

    private void setBrightness(float level) {
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.screenBrightness = level;
        getWindow().setAttributes(lp);
    }



    @android.annotation.SuppressLint("MissingPermission")
    private void startBluetoothServer() {
        new Thread(() -> {
            BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
            if (adapter == null) return;

            while (true) {
                try {
                    if (serverSocket == null) {
                        serverSocket = adapter.listenUsingRfcommWithServiceRecord("Aether", MY_UUID);
                    }

                    Log.d("SmartClock", "Waiting for Redmi connection...");

                    // This line pauses the thread until the Redmi tries to connect
                    BluetoothSocket socket = serverSocket.accept();

                    if (socket != null) {
                        // Check if the device is your Redmi
                        String incomingAddr = socket.getRemoteDevice().getAddress();
                        if (incomingAddr.equalsIgnoreCase(REDMI_ADDRESS)) {
                            handleData(socket); // This jumps to the logic we modified earlier
                        } else {
                            Log.e("SmartClock", "Blocked unknown device: " + incomingAddr);
                            socket.close();
                        }
                    }
                } catch (IOException e) {
                    Log.e("SmartClock", "Server Error: " + e.getMessage());
                    resetBluetoothState();
                    try { Thread.sleep(3000); } catch (InterruptedException ignored) {}
                }
            }
        }).start();
    }

    private void handleData(BluetoothSocket socket) {
        String connectedAddress = socket.getRemoteDevice().getAddress();
        if (!connectedAddress.equalsIgnoreCase(REDMI_ADDRESS)) {
            try { socket.close(); } catch (IOException ignored) {}
            return;
        }
        isBluetoothConnected = true;runOnUiThread(() -> Toast.makeText(this, "Redmi Linked", Toast.LENGTH_SHORT).show());
        try {
            socket.getOutputStream().write("CONNECTED_OK\n".getBytes());
            BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
            while (isBluetoothConnected) {
                String message = reader.readLine();
                if (message == null) break;
                if (message.startsWith("MUSIC:")) {
                    String[] parts = message.substring(6).split("\\|");
                    if (parts.length >= 2) {
                        Intent intent = new Intent(MainActivity.this, MusicActivity.class);
                        intent.putExtra("title", parts[0]);
                        intent.putExtra("artist", parts[1]);
                        intent.putExtra("image", (parts.length > 2) ? parts[2] : "NO_IMAGE");
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                        startActivity(intent);
                    }
                }
                if (message.contains("CALL:RING")) runOnUiThread(this::startRapidFlash);
            }
        } catch (IOException e) { resetBluetoothState(); }
    }

    private void resetBluetoothState() {
        isBluetoothConnected = false;
        serverSocket = null;
        runOnUiThread(() -> {
            updateDubyState();
            updateNotification(false);
        });
    }

    private void updateUI() {
        timeText.setText(new SimpleDateFormat("h:mm", Locale.getDefault()).format(new Date()));
        timeText.setTextColor(activeColor);
        String day = new SimpleDateFormat("EEE", Locale.getDefault()).format(new Date()).toUpperCase();
        String date = new SimpleDateFormat(" dd MMM", Locale.getDefault()).format(new Date()).toUpperCase();
        SpannableString ss = new SpannableString(day + date);
        ss.setSpan(new ForegroundColorSpan(activeColor), 0, day.length(), 0);
        dateText.setText(ss);
        updateBatteryAndWifi();
        checkAlarm();
        updateDubyState();
    }

    private void updateBatteryAndWifi() {
        Intent bStatus = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (bStatus != null) {
            int level = bStatus.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = bStatus.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
            int pct = (int) ((level / (float) scale) * 100);
            batteryIcon.setImageResource(getBatteryIcon(pct));
        }
        WifiManager wm = (WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
        wifiIcon.setVisibility((wm != null && wm.isWifiEnabled()) ? View.VISIBLE : View.GONE);
    }

    private int getBatteryIcon(int pct) {
        if (pct >= 85) return R.drawable.battery_100;
        if (pct >= 45) return R.drawable.battery_50;
        return R.drawable.battery_10;
    }

    private void checkAlarm() {
        AlarmManager am = (AlarmManager) getSystemService(ALARM_SERVICE);
        AlarmManager.AlarmClockInfo info = am.getNextAlarmClock();
        if (info != null) {
            alarmLayout.setVisibility(View.VISIBLE);
            alarmText.setText(new SimpleDateFormat("h:mm a", Locale.getDefault()).format(new Date(info.getTriggerTime())));
            alarmIcon.setColorFilter(activeColor, PorterDuff.Mode.SRC_IN);
        } else {
            alarmLayout.setVisibility(View.GONE);
        }
    }

    private void startRapidFlash() {
        if (statusDot == null) return;
        clearDuby();
        statusDot.setBackgroundTintList(ColorStateList.valueOf(Color.RED));
        currentAnim = ObjectAnimator.ofFloat(statusDot, "alpha", 1f, 0f);
        currentAnim.setDuration(200);
        currentAnim.setRepeatCount(ValueAnimator.INFINITE);
        currentAnim.setRepeatMode(ValueAnimator.REVERSE);
        currentAnim.start();
    }private void startSlowBreath() {
        if (isAnimatingPulse || statusDot == null) return;
        clearDuby();
        statusDot.setBackgroundTintList(ColorStateList.valueOf(Color.WHITE));
        currentAnim = ObjectAnimator.ofFloat(statusDot, "alpha", 1f, 0.2f);
        currentAnim.setDuration(2000);
        currentAnim.setRepeatCount(ValueAnimator.INFINITE);
        currentAnim.setRepeatMode(ValueAnimator.REVERSE);
        currentAnim.start();
    }

    private void startDoublePulse() {
        if (statusDot == null) return;
        clearDuby();
        isAnimatingPulse = true;
        statusDot.setBackgroundTintList(ColorStateList.valueOf(Color.rgb(128, 0, 128)));
        currentAnim = ObjectAnimator.ofFloat(statusDot, "alpha", 0f, 1f, 0f, 1f, 0f);
        currentAnim.setDuration(1500);
        currentAnim.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                isAnimatingPulse = false;
                updateDubyState();
            }
        });
        currentAnim.start();
    }

    private void clearDuby() {
        if (currentAnim != null) { currentAnim.cancel(); }
        if (statusDot != null) statusDot.setAlpha(1f);
    }

    private void updateDubyState() {
        if (isAnimatingPulse || statusDot == null) return;
        if (isBluetoothConnected) {
            clearDuby();
            statusDot.setBackgroundTintList(ColorStateList.valueOf(Color.BLUE));
            return;
        }
        Intent bStatus = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (bStatus != null) {
            int pct = (int) ((bStatus.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) / (float) bStatus.getIntExtra(BatteryManager.EXTRA_SCALE, -1)) * 100);
            int status = bStatus.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            boolean isCharging = (status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL);
            if (pct < 15 && !isCharging) startRapidFlash();
            else if (isCharging && pct < 100) startSlowBreath();
            else if (isCharging) { clearDuby(); statusDot.setBackgroundTintList(ColorStateList.valueOf(Color.GREEN)); }
            else { clearDuby(); statusDot.setAlpha(0.3f); statusDot.setBackgroundTintList(ColorStateList.valueOf(Color.GRAY)); }
        }
    }

    private void updateNotification(boolean connected) {
        android.app.NotificationManager nm = (android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (!connected) { nm.cancel(NOTIF_ID); return; }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            nm.createNotificationChannel(new android.app.NotificationChannel("duby_link", "Duby Link", android.app.NotificationManager.IMPORTANCE_LOW));
        }
        nm.notify(NOTIF_ID, new androidx.core.app.NotificationCompat.Builder(this, "duby_link")
                .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth).setContentTitle("Duby Link Active").setOngoing(true).build());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try { unregisterReceiver(dubyReceiver); if (serverSocket != null) serverSocket.close(); } catch (Exception ignored) {}
        handler.removeCallbacks(updateRunnable);
    }
}