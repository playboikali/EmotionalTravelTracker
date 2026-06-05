package com.example.emotionaltraveltracker.ui.map;

import android.graphics.Color;
import android.media.Image;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;

import java.util.ArrayList;
import java.util.List;

public class ImageViewerActivity extends AppCompatActivity {

    private float startY;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().requestFeature(Window.FEATURE_ACTIVITY_TRANSITIONS);

        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        root.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        ViewPager2 pager = new ViewPager2(this);
        pager.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));
        root.addView(pager);

        ImageView closeButton = new ImageView(this);
        closeButton.setImageResource(android.R.drawable.ic_menu_close_clear_cancel);
        closeButton.setColorFilter(Color.WHITE);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(120,120);
        params.gravity = Gravity.TOP | Gravity.END;
        params.setMargins(0,48,48,0);
        closeButton.setLayoutParams(params);
        closeButton.setPadding(20,20,20,20);
        closeButton.setOnClickListener(v -> finish());
        root.addView(closeButton);

        setContentView(root);

        ArrayList<String> uris = getIntent().getStringArrayListExtra("images");
        int startPosition = getIntent().getIntExtra("clicked_position", 0);

        List<Uri> list = new ArrayList<>();
        if (uris != null) {
            for (String s : uris) {
                list.add(Uri.parse(s));
            }
        }

        ImagePagerAdapter adapter = new ImagePagerAdapter(list, true);
        adapter.setOnImageClickListener((imageView,images, position) -> finish());

        pager.setAdapter(adapter);

        pager.setCurrentItem(startPosition, false);

    }
}
