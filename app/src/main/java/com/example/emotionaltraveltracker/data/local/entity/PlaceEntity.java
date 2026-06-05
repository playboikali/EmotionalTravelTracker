package com.example.emotionaltraveltracker.data.local.entity;

import android.net.Uri;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class PlaceEntity  implements Serializable {

    @DocumentId
    public String id;
    public double latitude;
    public double longitude;

    public String emotion;
    public String note;
    public String country;
    public String countryCode;
    public String locality;
    public long timestamp;
    public boolean isVisited;
    public String imageUris;

    public PlaceEntity(){}

    public PlaceEntity(double latitude, double longitude, String emotion, String note, long timestamp, boolean isVisited, String imageUris) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.emotion = emotion;
        this.note = note;
        this.timestamp = timestamp;
        this.isVisited = isVisited;
        this.imageUris = imageUris;
    }

    @Exclude
    public List<Uri> getImageUriList() {
        List<Uri> list = new ArrayList<>();

        if (imageUris == null || imageUris.isEmpty()) return list;

        String[] split = imageUris.split(",");

        for (String s : split) {
            try {
                list.add(Uri.parse(s));
            } catch (Exception e) {

            }
        }

        return list;
    }

    @Exclude
    public void setImageUriList(List<Uri> uris) {
        if (uris == null || uris.isEmpty()) {
            this.imageUris = "";
            return;
        }

        List<String> stringList = new ArrayList<>();
        for (Uri uri : uris) {
            stringList.add(uri.toString());
        }
        this.imageUris = android.text.TextUtils.join(",", stringList);
    }

}
