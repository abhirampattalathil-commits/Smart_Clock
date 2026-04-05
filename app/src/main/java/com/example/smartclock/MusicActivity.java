package com.example.smartclock;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.view.MotionEvent;
import android.view.WindowManager;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;
import jp.wasabeef.glide.transformations.BlurTransformation;

public class MusicActivity extends Activity {

    private ImageView imgAlbumArt, bgBlurredAlbum;
    private TextView tvTitle, tvArtist;
    private SeekBar volSeekBar;
    private ImageButton btnPlayPause;

    private float userBrightness = 0.7f;
    private boolean isPlaying = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_music);

        // Initialize UI
        imgAlbumArt = findViewById(R.id.img_album_art);
        bgBlurredAlbum = findViewById(R.id.bg_blurred_album);
        tvTitle = findViewById(R.id.songTitle);
        tvArtist = findViewById(R.id.artistName);
        volSeekBar = findViewById(R.id.redmiVolSeekBar);
        btnPlayPause = findViewById(R.id.btnPlayPause);

        // Buttons
        findViewById(R.id.btnPrev).setOnClickListener(v -> sendToRedmi("CMD:PREV"));
        findViewById(R.id.btnNext).setOnClickListener(v -> sendToRedmi("CMD:NEXT"));

        btnPlayPause.setOnClickListener(v -> {
            isPlaying = !isPlaying;
            btnPlayPause.setImageResource(isPlaying ? R.drawable.ic_pause_button : R.drawable.ic_play_button);
            sendToRedmi(isPlaying ? "CMD:PLAY" : "CMD:PAUSE");
        });

        volSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) sendToRedmi("VOL:" + progress);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    /**
     * This method handles incoming Bluetooth data from the Redmi.
     * Note: Android Studio may show this as "Unused" until we connect the BT Thread.
     */
    public void processBluetoothData(String data) {
        if (data.startsWith("MUSIC:")) {
            String[] parts = data.substring(6).split("\\|");
            if (parts.length >= 3) {
                runOnUiThread(() -> {
                    tvTitle.setText(parts[0]);
                    tvArtist.setText(parts[1]);

                    try {
                        byte[] decodedString = Base64.decode(parts[2], Base64.DEFAULT);
                        Bitmap bitmap = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                        imgAlbumArt.setImageBitmap(bitmap);

                        // Apply the Blur effect to the background using Glide
                        Glide.with(this).load(bitmap)
                                .apply(RequestOptions.bitmapTransform(new BlurTransformation(25, 3)))
                                .into(bgBlurredAlbum);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                });
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();
        int screenW = getResources().getDisplayMetrics().widthPixels;
        int screenH = getResources().getDisplayMetrics().heightPixels;

        if (event.getAction() == MotionEvent.ACTION_MOVE) {if (x < screenW * 0.3) { // Left Side: Brightness
            userBrightness = 1 - (y / screenH);
            if (userBrightness < 0.05f) userBrightness = 0.05f;
            WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.screenBrightness = userBrightness;
            getWindow().setAttributes(lp);
        } else if (x > screenW * 0.7) { // Right Side: Volume
            int vol = (int) ((1 - (y / screenH)) * 100);
            volSeekBar.setProgress(vol);
            sendToRedmi("VOL:" + vol);
        }
        }
        return super.onTouchEvent(event);
    }

    public void sendToRedmi(String message) {
        android.util.Log.d("BT_SEND", "Sending: " + message);
    }
}