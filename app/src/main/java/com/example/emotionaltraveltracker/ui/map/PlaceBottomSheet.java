package com.example.emotionaltraveltracker.ui.map;

import static com.example.emotionaltraveltracker.ui.map.FlagUtil.getFlagEmoji;

import android.app.AlertDialog;
import android.content.Intent;
import android.location.Address;
import android.location.Geocoder;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.viewpager2.widget.ViewPager2;
import androidx.core.app.ActivityOptionsCompat;

import com.example.emotionaltraveltracker.R;
import com.example.emotionaltraveltracker.data.local.entity.PlaceEntity;
import com.example.emotionaltraveltracker.ui.util.EmotionUiUtil;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PlaceBottomSheet extends BottomSheetDialogFragment {

    private static final String ARG_PLACE = "arg_place";

    private PlaceEntity place;

    public static PlaceBottomSheet newInstance(PlaceEntity place) {
        PlaceBottomSheet sheet = new PlaceBottomSheet();
        Bundle args = new Bundle();
        args.putSerializable(ARG_PLACE, place);
        sheet.setArguments(args);
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @NonNull ViewGroup container,
            @NonNull Bundle savedInstanceState
            ) {
        View view = inflater.inflate(R.layout.bottom_sheet_place, container, false);

        place = (PlaceEntity) getArguments().getSerializable(ARG_PLACE);

        TextView tvCity = view.findViewById(R.id.tv_city);
        TextView tvNotes = view.findViewById(R.id.tv_notes);
        ImageView imgEmoji = view.findViewById(R.id.tv_emoji);
        TextView tvCountry = view.findViewById(R.id.tv_country);
        TextView tvFlag = view.findViewById(R.id.tv_flag_emoji);
        ViewPager2 pager = view.findViewById(R.id.view_pager_images);
        List<Uri> images = place.getImageUriList() != null
                ? new ArrayList<>(place.getImageUriList())
                : new ArrayList<>();

        ImagePagerAdapter adapter = new ImagePagerAdapter(images, false);

        MaterialButton btnEdit = view.findViewById(R.id.btn_edit);
        MaterialButton btnDelete = view.findViewById(R.id.btn_delete);
        ImageView btnClose = view.findViewById(R.id.btn_close);
        ImageView statusIcon = view.findViewById(R.id.img_status);

        tvCountry.setText(place.country);
        tvFlag.setText(getFlagEmoji(place.country));
        tvNotes.setText(place.note);

        EmotionUiUtil.applyEmoji(imgEmoji, place.emotion);

        tvCity.setText(getCityName());

        if (images.isEmpty()) {
            images.add(Uri.parse("android.resource://" +
                    requireContext().getPackageName() + "/" +
                    R.mipmap.placeholder_foreground));
        }

        if (place.isVisited) {
            statusIcon.setImageResource(R.drawable.ic_check_24);
        } else {
            statusIcon.setImageResource(R.drawable.ic_bookmark_24);
        }

        btnClose.setOnClickListener(v -> dismiss());

        adapter.setOnImageClickListener((sharedView, list,position) -> {
            ArrayList<String> uriStrings = new ArrayList<>();
            for (Uri uri : list) {
                uriStrings.add(uri.toString());
            }

            Intent intent = new Intent(requireContext(), ImageViewerActivity.class);
            intent.putStringArrayListExtra("images", uriStrings);
            intent.putExtra("clicked_position", position);

            ActivityOptionsCompat options = ActivityOptionsCompat.makeSceneTransitionAnimation(
                    requireActivity(),
                    sharedView,
                    "image_transition_" + position
            );

            startActivity(intent, options.toBundle());
        });

        pager.setAdapter(adapter);

        btnEdit.setOnClickListener(v -> {
            Bundle result = new Bundle();
            result.putSerializable("place", place);

            getParentFragmentManager()
                    .setFragmentResult("edit_place", result);

            dismiss();
        });

        btnDelete.setOnClickListener(v -> {
            new AlertDialog.Builder(requireContext())
                    .setTitle("Delete place")
                    .setMessage("Are you sure you want to delete this place?")
                    .setPositiveButton("Delete", (dialog, which) -> {
                        Bundle result = new Bundle();
                        result.putSerializable("place", place);

                        getParentFragmentManager().setFragmentResult(
                                "delete_place",
                                result
                        );
                        dismiss();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        return view;
    }

    private String getCityName() {
        try {
            Geocoder geocoder = new Geocoder(requireContext(), Locale.getDefault());
            List<Address> addresses = geocoder.getFromLocation(place.latitude, place.longitude, 1);

            if (!addresses.isEmpty()) {
                return addresses.get(0).getLocality();
            }
        } catch (IOException ignored) {}

        return "Unknown place";
    }

}
