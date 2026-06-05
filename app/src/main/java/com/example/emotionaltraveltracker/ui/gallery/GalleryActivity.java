package com.example.emotionaltraveltracker.ui.gallery;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.emotionaltraveltracker.R;
import com.example.emotionaltraveltracker.ui.map.ImageViewerActivity;

import java.util.ArrayList;
import java.util.List;

public class GalleryActivity extends AppCompatActivity {
    private final List<Uri> imageUris = new ArrayList<>();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gallery);

        RecyclerView recyclerView = findViewById(R.id.recycler_gallery);
        recyclerView.setLayoutManager(new GridLayoutManager(this, 3));

        ArrayList<String> rawUris = getIntent().getStringArrayListExtra("images");
        if (rawUris != null) {
            for (String s : rawUris) {
                imageUris.add(Uri.parse(s));
            }
        }

        GalleryGridAdapter adapter = new GalleryGridAdapter(imageUris, position -> {
            ArrayList<String> uriStrings = new ArrayList<>();
            for (Uri uri : imageUris) {
                uriStrings.add(uri.toString());
            }

            Intent intent = new Intent(this, ImageViewerActivity.class);
            intent.putStringArrayListExtra("images", uriStrings);
            intent.putExtra("clicked_position", position);
            startActivity(intent);
        });

        recyclerView.setAdapter(adapter);
    }
}
