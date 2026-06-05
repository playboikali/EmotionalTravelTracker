package com.example.emotionaltraveltracker.ui.util;

import android.widget.ImageView;

import com.example.emotionaltraveltracker.R;
import com.google.android.material.chip.Chip;

import java.util.Arrays;
import java.util.List;

public class EmotionUiUtil {

    public static final String HAPPY = "HAPPY";
    public static final String SAD = "SAD";
    public static final String ANGRY = "ANGRY";
    public static final String RELAXED = "RELAXED";
    public static final String EXCITED = "EXCITED";
    public static final String STRESSED = "STRESSED";

    public static List<String> getAllEmotionKeys() {
        return Arrays.asList(
                HAPPY,
                SAD,
                ANGRY,
                RELAXED,
                EXCITED,
                STRESSED
        );
    }

    public static String normalize(String emotion) {
        if (emotion == null || emotion.trim().isEmpty()) {
            return "";
        }

        return emotion.trim().toUpperCase();
    }

    public static String getDisplayName(String emotion) {
        String clean = normalize(emotion);

        switch (clean) {
            case HAPPY:
                return "Happy";
            case SAD:
                return "Sad";
            case ANGRY:
                return "Angry";
            case RELAXED:
                return "Relaxed";
            case EXCITED:
                return "Excited";
            case STRESSED:
                return "Stressed";
            default:
                return "Unknown";
        }
    }

    public static int getEmojiDrawable(String emotion) {
        String clean = normalize(emotion);

        switch (clean) {
            case HAPPY:
                return R.drawable.emoji_happy;
            case SAD:
                return R.drawable.emoji_sad;
            case ANGRY:
                return R.drawable.emoji_angry;
            case RELAXED:
                return R.drawable.emoji_relaxed;
            case EXCITED:
                return R.drawable.emoji_excited;
            case STRESSED:
                return R.drawable.emoji_stressed;
            default:
                return R.drawable.emoji_happy;
        }
    }

    public static void applyEmoji(ImageView imageView, String emotion) {
        if (imageView == null) return;

        imageView.setImageResource(getEmojiDrawable(emotion));
        imageView.setContentDescription(getDisplayName(emotion));
    }

    public static void applyChipEmoji(Chip chip, String emotion) {
        if (chip == null) return;

        chip.setChipIconResource(getEmojiDrawable(emotion));
        chip.setChipIconVisible(true);
        chip.setText(getDisplayName(emotion));
    }
}