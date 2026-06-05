package com.example.emotionaltraveltracker.ui.map;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.location.Address;
import android.location.Geocoder;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.graphics.Canvas;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.emotionaltraveltracker.R;
import com.example.emotionaltraveltracker.data.local.entity.PlaceEntity;
import com.example.emotionaltraveltracker.ui.util.EmotionUiUtil;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MapFragment extends Fragment implements OnMapReadyCallback {

    private static final int ADD_PLACE_REQUEST = 1001;
    private GoogleMap mMap;
    private FirebaseFirestore firestore;
    private String userId;
    private final List<Marker> markers = new ArrayList<>();
    private ListenerRegistration placesListener;


    private PlaceEntity pendingPlace;
    private PlaceEntity selectedPlace;
    private Set<String> emotionFilters = new HashSet<>();
    private Set<String> countryFilters = new HashSet<>();
    private Set<String> statusFilters = new HashSet<>();
    private ChipGroup chipGroup;
    private ImageButton btnFilter;
    private TextView filterBadge;
    private static final int PICK_IMAGE_REQUEST = 1;
    private Uri selectedImageUri;


    public MapFragment() {
        super(R.layout.fragment_map);
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getArguments() != null) {
            pendingPlace = (PlaceEntity) getArguments().getSerializable("place");
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        firestore = FirebaseFirestore.getInstance();
        userId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        SupportMapFragment mapFragment =
                (SupportMapFragment) getChildFragmentManager().findFragmentById(R.id.map);

        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        chipGroup = view.findViewById(R.id.chip_filters_map);

        getParentFragmentManager().setFragmentResultListener(
                "edit_place",
                getViewLifecycleOwner(),
                (requestKey, bundle) -> {
                    PlaceEntity place = (PlaceEntity) bundle.getSerializable("place");

                    if (place == null) return;

                    Intent intent = new Intent(requireContext(), AddPlaceActivity.class);
                    intent.putExtra("place_id", place.id);
                    intent.putExtra("lat", place.latitude);
                    intent.putExtra("lng", place.longitude);
                    intent.putExtra("emotion", place.emotion);
                    intent.putExtra("notes", place.note);
                    intent.putExtra("isVisited", place.isVisited);

                    ArrayList<String> list = new ArrayList<>();
                    if (place.imageUris != null && !place.imageUris.isEmpty()) {
                        String[] split = place.imageUris.split(",");
                        for (String s : split) {
                            list.add(s);
                        }
                    }
                    intent.putStringArrayListExtra("imageUris", list);

                    startActivityForResult(intent, ADD_PLACE_REQUEST);
                }
        );
        getParentFragmentManager().setFragmentResultListener(
                "delete_place",
                getViewLifecycleOwner(),
                (key, bundle) -> {
                    PlaceEntity place = (PlaceEntity) bundle.getSerializable("place");
                    if (place == null) return;

                    deletePlace(place);
                }
        );

        btnFilter = view.findViewById(R.id.btn_filter_map);
        filterBadge = view.findViewById(R.id.tv_filter_badge_map);

        btnFilter.setOnClickListener(v -> {
            Set<String> uniqueCountries = new HashSet<>();
            for (Marker marker : markers) {
                PlaceEntity p = (PlaceEntity) marker.getTag();
                if (p != null && p.country != null && !p.country.isEmpty()) {
                    uniqueCountries.add(p.country);
                }
            }
            List<String> availableCountries = new ArrayList<>(uniqueCountries);

            FilterBottomSheet sheet = new FilterBottomSheet(
                    new HashSet<>(emotionFilters),
                    new HashSet<>(countryFilters),
                    new HashSet<>(statusFilters),
                    availableCountries
            );

            sheet.setListener((emotions, countries, statuses) -> {
                emotionFilters.clear();
                emotionFilters.addAll(emotions);

                countryFilters.clear();
                countryFilters.addAll(countries);

                statusFilters.clear();
                statusFilters.addAll(statuses);

                applyFilters();
                updateFilterChips();
                updateFilterIndicator();
            });

            sheet.show(getParentFragmentManager(), "map_filter");
        });

        updateFilterIndicator();
        updateFilterChips();
    }

    @Override
    public void onMapReady (@NonNull GoogleMap googleMap) {
        mMap = googleMap;

        LatLng sofia = new LatLng(42.6977, 23.3219);
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(sofia,12f));

        loadSavedPlaces();

        mMap.setOnMapLongClickListener(latLng -> {
            Intent intent = new Intent(requireContext(), AddPlaceActivity.class);
            intent.putExtra("lat", latLng.latitude);
            intent.putExtra("lng", latLng.longitude);
            startActivityForResult(intent,ADD_PLACE_REQUEST);
        });

        mMap.setOnMarkerClickListener(marker -> {
            PlaceEntity place = (PlaceEntity) marker.getTag();
            selectPlace(place);
            return true;
        });
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode != ADD_PLACE_REQUEST || resultCode != Activity.RESULT_OK || data == null) {
            return;
        }

        String placeId = data.getStringExtra("place_id");

        double lat = data.getDoubleExtra("lat", 0);
        double lng = data.getDoubleExtra("lng", 0);
        String emotion = data.getStringExtra("emotion");
        String notes = data.getStringExtra("notes");
        boolean isVisited = data.getBooleanExtra("isVisited", false);
        ArrayList<String> imageUris = data.getStringArrayListExtra("imageUris");

        PlaceEntity place = new PlaceEntity();
        place.latitude = lat;
        place.longitude = lng;
        place.emotion = emotion;
        place.note = notes;
        place.timestamp = System.currentTimeMillis();
        place.imageUris = joinUris(imageUris);
        place.isVisited = isVisited;

        fillLocationData(place);

        boolean isNewPlace = placeId == null || placeId.isEmpty();

        if (isNewPlace) {
            DocumentReference newPlaceRef =
                    firestore.collection("users")
                            .document(userId)
                            .collection("places")
                            .document();

            place.id = newPlaceRef.getId();

            newPlaceRef.set(place)
                    .addOnSuccessListener(unused -> {
                        // Новият marker ще бъде добавен от Firestore listener-а.
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(requireContext(),
                                "Could not save place.",
                                Toast.LENGTH_SHORT).show();
                    });

            return;
        }

        place.id = placeId;

        firestore.collection("users")
                .document(userId)
                .collection("places")
                .document(placeId)
                .set(place)
                .addOnSuccessListener(unused -> {
                    updateMarker(place);
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(requireContext(),
                            "Could not update place.",
                            Toast.LENGTH_SHORT).show();
                });
    }

    private void loadSavedPlaces() {
        if (placesListener != null) {
            placesListener.remove();
            placesListener = null;
        }

        if (firestore == null || userId == null || userId.isEmpty()) {
            return;
        }

        placesListener = firestore.collection("users")
                .document(userId)
                .collection("places")
                .addSnapshotListener((value, error) -> {
                    if (!isAdded() || getContext() == null || mMap == null) {
                        return;
                    }

                    if (error != null) {
                        return;
                    }

                    if (value == null) {
                        return;
                    }

                    mMap.clear();
                    markers.clear();

                    for (DocumentSnapshot doc : value.getDocuments()) {
                        PlaceEntity place = doc.toObject(PlaceEntity.class);

                        if (place != null) {
                            place.id = doc.getId();
                            addMarker(place);
                        }
                    }

                    applyFilters();

                    if (pendingPlace != null) {
                        selectPlace(pendingPlace);
                        pendingPlace = null;
                    }
                });
    }

    private void addMarker(PlaceEntity place) {
        if (place == null || mMap == null || !isAdded() || getContext() == null) {
            return;
        }

        LatLng latLng = new LatLng(place.latitude, place.longitude);

        Marker marker = mMap.addMarker(new MarkerOptions()
                .position(latLng)
                .title(place.locality != null ? place.locality : "Unknown place")
                .snippet(place.emotion)
                .icon(bitmapDescriptorFromDrawable(getPinDrawableForEmotion(place.emotion))));

        if (marker == null) {
            return;
        }

        marker.setTag(place);
        markers.add(marker);
    }

    private void updateMarker(PlaceEntity updatedPlace) {
        if (updatedPlace == null || updatedPlace.id == null || updatedPlace.id.isEmpty()) {
            return;
        }

        if (mMap == null || !isAdded() || getContext() == null) {
            return;
        }

        for (Marker marker : markers) {
            PlaceEntity place = (PlaceEntity) marker.getTag();

            if (place != null && place.id != null && place.id.equals(updatedPlace.id)) {
                marker.setPosition(new LatLng(updatedPlace.latitude, updatedPlace.longitude));
                marker.setTitle(updatedPlace.locality != null ? updatedPlace.locality : "Unknown place");
                marker.setSnippet(updatedPlace.emotion);

                marker.setIcon(
                        bitmapDescriptorFromDrawable(
                                getPinDrawableForEmotion(updatedPlace.emotion)
                        )
                );

                marker.setTag(updatedPlace);
                break;
            }
        }

        applyFilters();
    }

    private void deleteMarker(PlaceEntity deletedPlace) {
        for (int i = 0; i < markers.size(); i++) {
            Marker marker = markers.get(i);
            PlaceEntity place = (PlaceEntity) marker.getTag();

            if (place != null && place.id != null && place.id.equals(deletedPlace.id)) {
                marker.remove();
                markers.remove(i);
                break;
            }
        }
    }

    private void deletePlace(PlaceEntity place) {
        if (place == null || place.id == null || place.id.isEmpty()) {
            return;
        }

        firestore.collection("users")
                .document(userId)
                .collection("places")
                .document(place.id)
                .delete();
    }

    private void moveCameraToMarker(Marker marker) {
        mMap.animateCamera(
                CameraUpdateFactory.newLatLngZoom(
                        marker.getPosition(),
                        Math.max(mMap.getCameraPosition().zoom, 14f)
                )
        );
    }

    private void selectPlace(PlaceEntity place) {
        if (place == null || mMap == null) return;

        for (Marker marker : markers) {
            PlaceEntity taggedPlace = (PlaceEntity) marker.getTag();

            if (taggedPlace != null && taggedPlace.id != null && taggedPlace.id.equals(place.id)) {

                selectedPlace = taggedPlace;

                moveCameraToMarker(marker);

                PlaceBottomSheet
                        .newInstance(taggedPlace)
                        .show(getParentFragmentManager(), "place_sheet");

                break;
            }
        }
    }

    private void fillLocationData(PlaceEntity place) {
        try {
            Geocoder geocoder = new Geocoder(requireContext(), Locale.getDefault());
            List<Address> addresses =
                    geocoder.getFromLocation(place.latitude, place.longitude, 1);

            if (addresses != null && !addresses.isEmpty()) {
                Address address = addresses.get(0);

                place.country = address.getCountryName();
                place.countryCode = address.getCountryCode();

                if (place.country != null) {
                    place.country = place.country.trim();
                }

                if (place.countryCode != null) {
                    place.countryCode = place.countryCode.trim().toUpperCase(Locale.ROOT);
                }

                place.locality = address.getLocality();

                if (place.locality == null || place.locality.trim().isEmpty()) {
                    place.locality = address.getSubAdminArea();
                }

                if (place.locality == null || place.locality.trim().isEmpty()) {
                    place.locality = address.getAdminArea();
                }

                if (place.locality == null || place.locality.trim().isEmpty()) {
                    place.locality = place.country;
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void applyFilters() {
        for (Marker marker : markers) {
            PlaceEntity place = (PlaceEntity) marker.getTag();

            if (place == null) continue;

            boolean visible = true;

            //Emotion filter
            boolean matchesEmotion = emotionFilters.isEmpty() ||
                    (place.emotion != null && emotionFilters.contains(place.emotion));

            //Country filter
            boolean matchesCountry =
                    countryFilters.isEmpty() ||
                            (place.country != null && countryFilters.contains(place.country));

            boolean matchesStatus =
                    statusFilters.isEmpty()
                    || (place.isVisited && statusFilters.contains("VISITED"))
                    || (!place.isVisited && statusFilters.contains("WISHLISTED"));

            marker.setVisible(matchesEmotion && matchesCountry && matchesStatus);
        }
    }

    private void updateFilterIndicator() {

        int count = emotionFilters.size()
                + countryFilters.size()
                + statusFilters.size();

        if (count > 0) {
            btnFilter.setColorFilter(Color.parseColor("#9C27B0"));
            filterBadge.setVisibility(View.VISIBLE);

            if (count > 99) {
                filterBadge.setText("99+");
            } else {
                filterBadge.setText(String.valueOf(count));
            }

        } else {
            btnFilter.clearColorFilter();
            filterBadge.setVisibility(View.GONE);
        }


    }

    private void updateFilterChips() {
        chipGroup.removeAllViews();

        //EMOTIONS
        for (String emotion : emotionFilters) {
            Chip chip = new Chip(requireContext());

            chip.setText(EmotionUiUtil.getDisplayName(emotion));
            chip.setChipIconResource(EmotionUiUtil.getEmojiDrawable(emotion));
            chip.setChipIconVisible(true);

            // Важно: ако XML drawable-ите са цветни, това пази оригиналните им цветове.
            chip.setChipIconTint(null);

            chip.setCloseIconVisible(true);

            chip.setChipBackgroundColorResource(R.color.chip_background);
            chip.setChipStrokeWidth(1.5f);
            chip.setChipStrokeColorResource(R.color.chip_stroke);

            chip.setTextSize(13f);

            chip.setOnCloseIconClickListener(v -> {
                emotionFilters.remove(emotion);

                applyFilters();
                updateFilterChips();
                updateFilterIndicator();
            });

            chipGroup.addView(chip);
        }

        //COUNTRIES
        for (String country : countryFilters) {
            Chip chip = new Chip(requireContext());
            chip.setText(FlagUtil.getFlagEmoji(country) + " " + country);
            chip.setCloseIconVisible(true);

            chip.setChipBackgroundColorResource(R.color.chip_background);
            chip.setChipStrokeWidth(1.5f);
            chip.setChipStrokeColorResource(R.color.chip_stroke);

            chip.setTextSize(13f);

            chip.setOnCloseIconClickListener(v -> {
                countryFilters.remove(country);

                applyFilters();
                updateFilterChips();
                updateFilterIndicator();
            });
            chipGroup.addView(chip);
        }

        for (String status : statusFilters) {
            Chip chip = new Chip(requireContext());

            if (status.equals("VISITED")) {
                chip.setText("Visited");
                chip.setChipIconResource(R.drawable.ic_check_24);
            } else if (status.equals("WISHLISTED")) {
                chip.setText("Wishlisted");
                chip.setChipIconResource(R.drawable.ic_bookmark_24);
            }

            chip.setChipIconVisible(true);
            chip.setCloseIconVisible(true);

            chip.setChipBackgroundColorResource(R.color.chip_background);
            chip.setChipStrokeWidth(1.5f);
            chip.setChipStrokeColorResource(R.color.chip_stroke);

            chip.setTextSize(13f);

            chip.setOnCloseIconClickListener(v -> {
                statusFilters.remove(status);

                applyFilters();
                updateFilterChips();
                updateFilterIndicator();
            });

            chipGroup.addView(chip);
        }

        chipGroup.setVisibility(
                chipGroup.getChildCount() == 0 ? View.GONE : View.VISIBLE
        );
    }

    private BitmapDescriptor bitmapDescriptorFromDrawable(int drawableResId) {
        if (!isAdded() || getContext() == null) {
            return BitmapDescriptorFactory.defaultMarker();
        }

        Drawable drawable = ContextCompat.getDrawable(requireContext(), drawableResId);

        if (drawable == null) {
            return BitmapDescriptorFactory.defaultMarker();
        }

        int width = dpToPx(48);
        int height = dpToPx(48);

        drawable.setBounds(0,0,width,height);

        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        drawable.draw(canvas);

        return BitmapDescriptorFactory.fromBitmap(bitmap);
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    private int getPinDrawableForEmotion(String emotion) {
        if (emotion == null) {
            return R.drawable.pin_neutral;
        }

        switch (emotion) {
            case "HAPPY":
                return R.drawable.pin_happy;

            case "SAD":
                return R.drawable.pin_sad;

            case "ANGRY":
                return R.drawable.pin_angry;

            case "RELAXED":
                return R.drawable.pin_relaxed;

            case "EXCITED":
                return R.drawable.pin_excited;

            case "STRESSED":
                return R.drawable.pin_stressed;

            default:
                return R.drawable.pin_neutral;
        }
    }

    private String capitalize(String text) {
        if (text == null || text.isEmpty()) return "";
        return text.substring(0, 1) + text.substring(1).toLowerCase();
    }

    private String joinUris(ArrayList<String> uris) {
        if (uris == null || uris.isEmpty()) return "";
        return android.text.TextUtils.join(",", uris);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        if (placesListener != null) {
            placesListener.remove();
            placesListener = null;
        }

        markers.clear();
        mMap = null;
    }
}