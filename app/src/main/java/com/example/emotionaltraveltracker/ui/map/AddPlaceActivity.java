package com.example.emotionaltraveltracker.ui.map;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;

import com.example.emotionaltraveltracker.R;
import com.example.emotionaltraveltracker.ui.util.EmotionUiUtil;
import com.google.android.material.button.MaterialButtonToggleGroup;

import java.util.ArrayList;


public class AddPlaceActivity extends AppCompatActivity {

    private String selectedEmotion = null;
    private String placeId = null;
    private double lat, lng;
    private ArrayList<Uri> selectedImageUris = new ArrayList<>();
    private ActivityResultLauncher<PickVisualMediaRequest> pickImages;
    MaterialButtonToggleGroup visitToggle;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_place);

        EditText notesInput = findViewById(R.id.et_notes);
        Button btnPickImage = findViewById(R.id.btn_pick_image);
        Button saveBtn = findViewById(R.id.btn_save);
        Button cancelBtn = findViewById(R.id.btn_cancel);
        visitToggle = findViewById(R.id.toggle_visit_state);
        ViewPager2 pager = findViewById(R.id.view_pager_preview);

        lat = getIntent().getDoubleExtra("lat", 0);
        lng = getIntent().getDoubleExtra("lng", 0);
        placeId = getIntent().getStringExtra("place_id");

        TextView title = findViewById(R.id.tv_add_place_title);
        TextView subtitle = findViewById(R.id.tv_add_place_subtitle);

        if (placeId != null && !placeId.isEmpty()) {
            title.setText("Edit Emotional Place");
            subtitle.setText("Update the emotion, status, notes or photos for this place.");
        } else {
            title.setText("Add Emotional Place");
            subtitle.setText("Save how this place made you feel.");
        }

        String emotionFromIntent = getIntent().getStringExtra("emotion");
        String notesFromIntent = getIntent().getStringExtra("notes");
        ArrayList<String> imageUrisFromIntent = getIntent().getStringArrayListExtra("imageUris");
        boolean isVisitedFromIntent = getIntent().getBooleanExtra("isVisited", false);

        if (isVisitedFromIntent) {
            visitToggle.check(R.id.btn_visited);
        } else {
            visitToggle.check(R.id.btn_wishlist);
        }

        pickImages = registerForActivityResult(
                new ActivityResultContracts.PickMultipleVisualMedia(10),
                uris -> {

                    if (uris == null || uris.isEmpty()) return;

                    for (Uri uri : uris) {

                        getContentResolver().takePersistableUriPermission(
                                uri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                        );

                        if (!selectedImageUris.contains(uri)) {
                            selectedImageUris.add(uri);
                        }
                    }

                    pager.setAdapter(new ImagePagerAdapter(selectedImageUris, true));
                }
        );

        if (imageUrisFromIntent != null) {
            for (String uriStr : imageUrisFromIntent) {
                selectedImageUris.add(Uri.parse(uriStr));
            }
            pager.setAdapter(new ImagePagerAdapter(selectedImageUris,true));
            pager.setCurrentItem(selectedImageUris.size() - 1, true);
        }

        if (notesFromIntent != null) {
            notesInput.setText(notesFromIntent);
        }

        setupEmotionButtons();

        if (emotionFromIntent != null) {
            preselectEmotion(emotionFromIntent);
        }

        btnPickImage.setOnClickListener(v -> pickImages.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()
        ));

        saveBtn.setOnClickListener(v -> {
            if (selectedEmotion == null) {
                Toast.makeText(this, "Please select an emotion", Toast.LENGTH_SHORT).show();
                return;
            }

            Intent result = new Intent();

            if (placeId != null) {
                result.putExtra("place_id", placeId);
            }

            result.putExtra("emotion", selectedEmotion);
            result.putExtra("notes", notesInput.getText().toString());
            result.putExtra("lat", lat);
            result.putExtra("lng", lng);
            boolean isVisited = visitToggle.getCheckedButtonId() == R.id.btn_visited;
            result.putExtra("isVisited",isVisited);

            ArrayList<String> uriStrings = new ArrayList<>();
            for (Uri uri : selectedImageUris) {
                uriStrings.add(uri.toString());
            }
            result.putStringArrayListExtra("imageUris", uriStrings);

            setResult(Activity.RESULT_OK, result);
            finish();
        });

        cancelBtn.setOnClickListener(v -> finish());
    }

    private void setupEmotionButtons() {
        LinearLayout container = findViewById(R.id.emotion_container);

        for (int i = 0; i < container.getChildCount(); i++) {

            View row = container.getChildAt(i);

            if (row instanceof LinearLayout) {
                LinearLayout rowLayout = (LinearLayout) row;

                for (int j = 0; j <rowLayout.getChildCount(); j++) {

                    View emotionView = rowLayout.getChildAt(j);

                    Object tag = emotionView.getTag();

                    if (tag != null && emotionView instanceof LinearLayout) {
                        LinearLayout emotionItem = (LinearLayout) emotionView;

                        for (int k = 0; k < emotionItem.getChildCount(); k++) {
                            View child = emotionItem.getChildAt(k);

                            if (child instanceof ImageView) {
                                EmotionUiUtil.applyEmoji((ImageView) child, tag.toString());
                                break;
                            }
                        }
                    }

                    emotionView.setClickable(true);
                    emotionView.setFocusable(true);

                    emotionView.setOnClickListener(v -> {
                        clearSelection(container);
                        v.setSelected(true);

                        if (v.getTag() != null) {
                            selectedEmotion = v.getTag().toString();
                        }
                    });
                }
            }

        }
    }

    private void preselectEmotion(String emotion) {
        LinearLayout container = findViewById(R.id.emotion_container);

        for (int i = 0; i < container.getChildCount(); i++) {
            View row = container.getChildAt(i);

            if (row instanceof LinearLayout) {
                LinearLayout rowLayout = (LinearLayout) row;

                for (int j = 0; j < rowLayout.getChildCount(); j++) {
                    View emotionView = rowLayout.getChildAt(j);

                    if (emotion.equals(emotionView.getTag())) {
                        emotionView.setSelected(true);
                        selectedEmotion = emotion;
                        return;
                    }
                }
            }
        }
    }

    private void clearSelection(LinearLayout container) {
        for (int i = 0; i < container.getChildCount(); i++) {
            View row = container.getChildAt(i);

            if(row instanceof LinearLayout) {
                LinearLayout rowLayout = (LinearLayout) row;

                for (int j = 0; j < rowLayout.getChildCount(); j++) {
                    rowLayout.getChildAt(j).setSelected(false);
                }
            }
        }
    }
}