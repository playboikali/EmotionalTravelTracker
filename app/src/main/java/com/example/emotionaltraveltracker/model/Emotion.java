package com.example.emotionaltraveltracker.model;

public enum Emotion {
    HAPPY("Happy"),
    SAD("Sad"),
    ANGRY("Angry"),
    RELAXED("Relaxed"),
    EXCITED("Excited"),
    STRESSED("Stressed"),
    NEUTRAL("Neutral");

    private final String displayName;

    Emotion(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static String[] getNames() {
        Emotion[] values = Emotion.values();
        String[] names = new String[values.length];

        for (int i = 0; i < values.length; i++) {
            names[i] = values[i].getDisplayName();
        }
        return names;
    }
}
