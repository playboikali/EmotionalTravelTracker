package com.example.emotionaltraveltracker.ui.map;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.emotionaltraveltracker.R;
import com.example.emotionaltraveltracker.ui.util.EmotionUiUtil;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class FilterBottomSheet extends BottomSheetDialogFragment {

    public interface FilterListener {
        void onApply(Set<String> emotions, Set<String> countries, Set<String> statuses);
    }

    private FilterListener listener;
    private Set<String> selectedEmotions;
    private Set<String> selectedCountries;
    private Set<String> selectedStatuses;
    private List<String> availableCountries;

    public FilterBottomSheet(Set<String> emotions, Set<String> countries, Set<String> statuses, List<String> availableCountries) {
        this.selectedEmotions = new HashSet<>(emotions);
        this.selectedCountries = new HashSet<>(countries);
        this.selectedStatuses = new HashSet<>(statuses);
        this.availableCountries = availableCountries;
    }

    public void setListener(FilterListener listener) {
        this.listener = listener;
    }

    @Nullable
    @Override
    public View onCreateView(
        @NonNull LayoutInflater inflater,
        @Nullable ViewGroup container,
        @Nullable Bundle savedInstanceState
    ) {
        View view = inflater.inflate(R.layout.bottomsheet_filter, container, false);

        ChipGroup statusChips = view.findViewById(R.id.chips_status);
        ChipGroup emotionChips = view.findViewById(R.id.chips_emotions);
        ChipGroup countryChips = view.findViewById(R.id.chips_countries);

        MaterialButton btnClear = view.findViewById(R.id.btn_clear);
        MaterialButton btnApply = view.findViewById(R.id.btn_apply);

        Chip visitedChip = createFilterChip("Visited", selectedStatuses.contains("VISITED"));
        visitedChip.setChipIconResource(R.drawable.ic_check_24);
        visitedChip.setChipIconVisible(true);

        Chip wishlistChip = createFilterChip("Wishlisted", selectedStatuses.contains("WISHLISTED"));
        wishlistChip.setChipIconResource(R.drawable.ic_bookmark_24);
        wishlistChip.setChipIconVisible(true);

        visitedChip.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                selectedStatuses.add("VISITED");
            } else {
                selectedStatuses.remove("VISITED");
            }
        });

        wishlistChip.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                selectedStatuses.add("WISHLISTED");
            } else {
                selectedStatuses.remove("WISHLISTED");
            }
        });

        statusChips.addView(visitedChip);
        statusChips.addView(wishlistChip);


        for (String emotion : EmotionUiUtil.getAllEmotionKeys()) {
            Chip chip = createFilterChip(
                    EmotionUiUtil.getDisplayName(emotion),
                    selectedEmotions.contains(emotion)
            );

            EmotionUiUtil.applyChipEmoji(chip, emotion);

            chip.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    selectedEmotions.add(emotion);
                } else {
                    selectedEmotions.remove(emotion);
                }
            });

            emotionChips.addView(chip);
        }

        for (String country : availableCountries) {
            Chip chip = createFilterChip(
                    FlagUtil.getFlagEmoji(country) + " " + country,
                    selectedCountries.contains(country)
            );

            chip.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    selectedCountries.add(country);
                } else {
                    selectedCountries.remove(country);
                }
            });

            countryChips.addView(chip);
        }

        btnClear.setOnClickListener(v -> {
            selectedEmotions.clear();
            selectedCountries.clear();
            selectedStatuses.clear();

            if (listener != null) {
                listener.onApply(selectedEmotions, selectedCountries, selectedStatuses);
            }

            dismiss();
        });

        btnApply.setOnClickListener(v -> {
            if (listener != null) {
                listener.onApply(selectedEmotions, selectedCountries, selectedStatuses);
            }

            dismiss();
        });

        return view;
    }

    private Chip createFilterChip(String text, boolean checked) {
        Chip chip = new Chip(requireContext());

        chip.setText(text);
        chip.setCheckable(true);
        chip.setChecked(checked);
        chip.setTextSize(14f);
        chip.setChipCornerRadius(28f);

        ColorStateList bgStates = new ColorStateList(
                new int[][]{
                        new int[]{android.R.attr.state_checked},
                        new int[]{}
                },
                new int[]{
                        Color.WHITE,
                        Color.parseColor("#F7F7F7")
                }
        );

        ColorStateList textStates = new ColorStateList(
                new int[][]{
                        new int[]{android.R.attr.state_checked},
                        new int[]{}
                },
                new int[]{
                        Color.parseColor("#000000"),
                        Color.parseColor("#000000")
                }
        );

        ColorStateList strokeStates = new ColorStateList(
                new int[][]{
                        new int[]{android.R.attr.state_checked},
                        new int[]{}
                },
                new int[]{
                        Color.parseColor("#9C27B0"),
                        Color.parseColor("#DDDDDD")
                }
        );

        chip.setChipBackgroundColor(bgStates);
        chip.setTextColor(textStates);
        chip.setChipStrokeColor(strokeStates);
        chip.setChipStrokeWidth(1.5f);

        chip.setRippleColor(ColorStateList.valueOf(Color.parseColor("#22000000")));

        return chip;
    }

}
