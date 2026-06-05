package com.example.emotionaltraveltracker.model;

public class Place {
    private double latitude;
    private double longitude;
    private Emotion emotion;
    private String note;

    public Place(double latitude, double longitude, Emotion emotion, String note) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.emotion = emotion;
        this.note = note;
    }

    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public Emotion getEmotion() { return emotion; }
    public String getNote() { return note; }
}
