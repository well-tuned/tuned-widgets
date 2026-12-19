package com.tarek.tunedwidgets;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Full-screen interactive wallpaper position picker.
 * Users drag the glass widget preview box over their actual wallpaper to match
 * the exact spot where the widget sits on their home screen.
 */
public class PositionPickerActivity extends Activity {

    private int offsetYPercent;
    private int offsetXPercent;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);

        MediaState.loadWallpaperFromProvider(this);
        if (MediaState.wallpaperBitmap == null || MediaState.wallpaperBitmap.isRecycled()) {
            Toast.makeText(this, "Pick a wallpaper in Tuned WallpaperManager first", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        offsetXPercent = AppPrefs.getWallpaperOffsetX(this);
        offsetYPercent = AppPrefs.getWallpaperOffsetY(this);

        FrameLayout root = new FrameLayout(this);

        // Full-screen actual wallpaper preview (CENTER_CROP matches Android WallpaperManager).
        ImageView bg = new ImageView(this);
        bg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        bg.setImageBitmap(MediaState.wallpaperBitmap);
        root.addView(bg, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        ));

        // Draggable widget frame showing the exact crop area.
        FrameLayout dragBox = new FrameLayout(this);
        dragBox.setBackgroundResource(R.drawable.disc_btn_bg);
        android.graphics.drawable.GradientDrawable boxBg = new android.graphics.drawable.GradientDrawable();
        boxBg.setColor(0x33FFFFFF);
        boxBg.setCornerRadius(22f * getResources().getDisplayMetrics().density);
        boxBg.setStroke((int) (2.5f * getResources().getDisplayMetrics().density), 0xFFFFFFFF);
        dragBox.setBackground(boxBg);

        TextView boxLabel = new TextView(this);
        boxLabel.setText("Drag to where your widget sits");
        boxLabel.setTextColor(0xFFFFFFFF);
        boxLabel.setTextSize(13f);
        boxLabel.setGravity(Gravity.CENTER);
        dragBox.addView(boxLabel, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        ));

        int boxW = Math.round(getResources().getDisplayMetrics().widthPixels * 0.90f);
        int boxH = Math.round(boxW * (220f / 640f));
        FrameLayout.LayoutParams boxParams = new FrameLayout.LayoutParams(boxW, boxH);
        root.addView(dragBox, boxParams);

        // Top info hint.
        TextView hint = new TextView(this);
        hint.setText("Drag the glass box to match your home screen widget\nY: " + offsetYPercent + "%");
        hint.setTextColor(0xFFFFFFFF);
        hint.setTextSize(13f);
        hint.setGravity(Gravity.CENTER);
        hint.setBackgroundColor(0x88000000);
        int pad = (int) (14 * getResources().getDisplayMetrics().density);
        hint.setPadding(pad, (int) (42 * getResources().getDisplayMetrics().density), pad, pad);
        root.addView(hint, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP
        ));

        // Bottom Save / Cancel bar.
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setPadding(pad, pad, pad, (int) (36 * getResources().getDisplayMetrics().density));
        bar.setBackgroundColor(0x99000000);

        Button cancelBtn = new Button(this);
        cancelBtn.setText("Cancel");
        cancelBtn.setAllCaps(false);
        cancelBtn.setTextColor(0xFFFFFFFF);
        cancelBtn.setBackgroundResource(R.drawable.btn_secondary_bg);
        cancelBtn.setOnClickListener(v -> finish());

        View spacer = new View(this);

        Button saveBtn = new Button(this);
        saveBtn.setText("Save Position");
        saveBtn.setAllCaps(false);
        saveBtn.setTextColor(0xFFFFFFFF);
        saveBtn.setBackgroundResource(R.drawable.btn_primary_bg);
        saveBtn.setOnClickListener(v -> {
            AppPrefs.setWallpaperOffsetX(this, offsetXPercent);
            AppPrefs.setWallpaperOffsetY(this, offsetYPercent);
            MediaState.forceRebuild(this);
            TunedMusicWidgetProvider.refreshAllWidgets(this);
            Toast.makeText(this, "Glass aligned (Y: " + offsetYPercent + "%)", Toast.LENGTH_SHORT).show();
            finish();
        });

        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(0, (int) (48 * getResources().getDisplayMetrics().density), 1f);
        bar.addView(cancelBtn, btnLp);
        bar.addView(spacer, new LinearLayout.LayoutParams((int) (12 * getResources().getDisplayMetrics().density), 1));
        bar.addView(saveBtn, btnLp);

        root.addView(bar, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
        ));

        root.post(() -> {
            int maxX = Math.max(0, root.getWidth() - boxW);
            int maxY = Math.max(0, root.getHeight() - boxH);
            dragBox.setX(maxX * (offsetXPercent / 100f));
            dragBox.setY(maxY * (offsetYPercent / 100f));
        });

        dragBox.setOnTouchListener(new View.OnTouchListener() {
            float dX, dY;

            @Override
            public boolean onTouch(View view, MotionEvent event) {
                int maxX = Math.max(1, root.getWidth() - view.getWidth());
                int maxY = Math.max(1, root.getHeight() - view.getHeight());
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        dX = view.getX() - event.getRawX();
                        dY = view.getY() - event.getRawY();
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float newX = Math.max(0f, Math.min(maxX, event.getRawX() + dX));
                        float newY = Math.max(0f, Math.min(maxY, event.getRawY() + dY));
                        view.setX(newX);
                        view.setY(newY);
                        offsetXPercent = Math.round((newX / maxX) * 100f);
                        offsetYPercent = Math.round((newY / maxY) * 100f);
                        hint.setText("Drag the glass box to match your home screen widget\nY: " + offsetYPercent + "%");
                        return true;
                    default:
                        return false;
                }
            }
        });

        setContentView(root);
    }
}
