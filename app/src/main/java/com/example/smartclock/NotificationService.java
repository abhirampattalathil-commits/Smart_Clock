package com.example.smartclock;

import android.app.Notification;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.drawable.Icon;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.util.Base64;

import java.io.ByteArrayOutputStream;

public class NotificationService extends NotificationListenerService {

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        // Filter for Music Apps (Spotify, YouTube Music, etc.)
        if (!isMusicApp(sbn.getPackageName())) return;

        Bundle extras = sbn.getNotification().extras;
        String title = extras.getString(Notification.EXTRA_TITLE);
        String artist = extras.getString(Notification.EXTRA_TEXT);

        // Get Album Art (Large Icon)
        Bitmap albumArt = null;
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            Icon largeIcon = sbn.getNotification().getLargeIcon();
            if (largeIcon != null) {
                // Convert Icon to Bitmap (Requires helper or context)
                // For simplicity in this broadcast, we pull from extras if available
                albumArt = (Bitmap) extras.get(Notification.EXTRA_LARGE_ICON);
            }
        }

        if (title != null && artist != null) {
            String imageEncoded = "NO_IMAGE";

            if (albumArt != null) {
                imageEncoded = encodeBitmapToBase64(albumArt);
            }

            // Create the Packet: MUSIC:Title|Artist|Base64Data
            Intent intent = new Intent("com.example.smartclockcontroller.NEW_MUSIC");
            intent.putExtra("bt_payload", "MUSIC:" + title + "|" + artist + "|" + imageEncoded);
            sendBroadcast(intent);
        }
    }

    private boolean isMusicApp(String packageName) {
        // Add common music player package names here
        return packageName.contains("spotify") ||
                packageName.contains("music") ||
                packageName.contains("player");
    }

    private String encodeBitmapToBase64(Bitmap bitmap) {
        // Resize to 300x300 to prevent the Bluetooth intent from being too heavy
        Bitmap resized = Bitmap.createScaledBitmap(bitmap, 300, 300, true);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        resized.compress(Bitmap.CompressFormat.JPEG, 70, baos); // 70% quality to save bandwidth
        byte[] b = baos.toByteArray();
        return Base64.encodeToString(b, Base64.DEFAULT);
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        // Optional: Send a "STOP" command if the music notification is swiped away
    }
}