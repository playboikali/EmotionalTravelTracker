package com.example.emotionaltraveltracker.ui.list;

import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.example.emotionaltraveltracker.ui.map.FilterBottomSheet;
import com.example.emotionaltraveltracker.ui.map.FlagUtil;
import com.example.emotionaltraveltracker.ui.util.EmotionUiUtil;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.radiobutton.MaterialRadioButton;

import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.ItemTouchHelper;

import com.example.emotionaltraveltracker.R;
import com.example.emotionaltraveltracker.data.local.entity.PlaceEntity;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import android.text.Editable;
import android.text.TextWatcher;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class PlacesFragment extends Fragment {

    public interface OnPlaceSelectedListener {
        void onPlaceSelected(PlaceEntity place);
    }

    private OnPlaceSelectedListener callback;
    private FirebaseFirestore firestore;
    private FirebaseAuth auth;
    private PlaceAdapter adapter;
    private boolean noDataAtAll = false;
    private ChipGroup chipGroup;
    private ChipGroup emptyFiltersChipGroup;
    private ImageButton btnFilter;
    private TextView filterBadge;
    private View emptyLayout;
    private RecyclerView recyclerView;
    private TextView emptyTitle;
    private TextView emptySubtitle;

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);

        if (context instanceof OnPlaceSelectedListener) {
            callback = (OnPlaceSelectedListener) context;
        }
    }

    @Override
    public View onCreateView(
            LayoutInflater inflater, ViewGroup container,
            Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_places, container, false);

        firestore = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
        String userId = auth.getCurrentUser().getUid();

        //View references
        recyclerView = view.findViewById(R.id.recycler_places);
        emptyLayout = view.findViewById(R.id.layout_empty);
        emptyTitle = view.findViewById(R.id.tv_empty_title);
        emptySubtitle = view.findViewById(R.id.tv_empty_subtitle);
        emptyFiltersChipGroup = view.findViewById(R.id.chip_empty_filters);
        TextInputLayout searchLayout = view.findViewById(R.id.layout_search);
        TextInputEditText searchEdit = view.findViewById(R.id.edit_search);
        ImageButton btnSort = view.findViewById(R.id.btn_sort);
        btnFilter = view.findViewById(R.id.btn_filter);
        filterBadge = view.findViewById(R.id.tv_filter_badge);
        chipGroup = view.findViewById(R.id.chip_filters);

        //RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.addItemDecoration(new StickyHeaderDecoration());

        adapter = new PlaceAdapter(place -> {
            if (callback != null) {
                callback.onPlaceSelected(place);
            }
        },
                place -> {

                    new AlertDialog.Builder(requireContext())
                            .setTitle("Delete place?")
                            .setMessage("Are you sure you want to delete this place?")
                            .setPositiveButton("Delete", (d, w) -> {
                                if (place.id != null) {

                                    adapter.setOpenedPosition(-1);

                                    firestore.collection("users")
                                            .document(userId)
                                            .collection("places")
                                            .document(place.id)
                                            .delete()
                                            .addOnSuccessListener(aVoid -> {

                                            });
                                }
                            })
                            .setNegativeButton("Cancel", (d, w) -> {
                                adapter.closeOpenItem();
                            })
                            .show();
                }
        );

        recyclerView.setAdapter(adapter);

        recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                adapter.closeOpenItem();
            }
        });

        ItemTouchHelper.SimpleCallback swipeCallback =
                new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {

                    private static final float BUTTON_WIDTH = 220f;

                    @Override
                    public boolean onMove(
                            @NonNull RecyclerView recyclerView,
                            @NonNull RecyclerView.ViewHolder viewHolder,
                            @NonNull RecyclerView.ViewHolder target) {
                        return false;
                    }

                    @Override
                    public int getMovementFlags(
                            @NonNull RecyclerView recyclerView,
                            @NonNull RecyclerView.ViewHolder viewHolder) {

                        if (adapter.getItemViewType(viewHolder.getAdapterPosition()) != 1) {
                            return 0;
                        }

                        return makeMovementFlags(0, ItemTouchHelper.LEFT);
                    }

                    @Override
                    public float getSwipeThreshold(@NonNull RecyclerView.ViewHolder viewHolder) {
                        // Важно: не позволяваме реален swipe delete.
                        // Swipe-ът само отваря бутона.
                        return 1f;
                    }

                    @Override
                    public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                        // Не трием тук.
                        adapter.notifyItemChanged(viewHolder.getAdapterPosition());
                    }

                    @Override
                    public void onChildDraw(
                            @NonNull Canvas c,
                            @NonNull RecyclerView recyclerView,
                            @NonNull RecyclerView.ViewHolder viewHolder,
                            float dX,
                            float dY,
                            int actionState,
                            boolean isCurrentlyActive) {

                        if (actionState != ItemTouchHelper.ACTION_STATE_SWIPE) {
                            super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive);
                            return;
                        }

                        int position = viewHolder.getAdapterPosition();

                        if (position == RecyclerView.NO_POSITION) return;

                        if (adapter.getItemViewType(position) != 1) return;

                        // Ако има друго отворено място, затваряме го.
                        if (adapter.getOpenedPosition() != -1 && adapter.getOpenedPosition() != position) {
                            adapter.closeOpenItem();
                        }

                        View card = ((PlaceAdapter.PlaceViewHolder) viewHolder).card;

                        float newX = Math.max(-BUTTON_WIDTH, Math.min(0, dX));
                        card.setTranslationX(newX);

                        if (!isCurrentlyActive) {
                            if (Math.abs(newX) > BUTTON_WIDTH / 2f) {
                                card.animate()
                                        .translationX(-BUTTON_WIDTH)
                                        .setDuration(180)
                                        .start();

                                adapter.setOpenedPosition(position);
                            } else {
                                card.animate()
                                        .translationX(0)
                                        .setDuration(180)
                                        .start();

                                adapter.setOpenedPosition(-1);
                            }
                        }
                    }

                    @Override
                    public void clearView(
                            @NonNull RecyclerView recyclerView,
                            @NonNull RecyclerView.ViewHolder viewHolder) {
                        super.clearView(recyclerView, viewHolder);

                        int position = viewHolder.getAdapterPosition();
                        if (position == RecyclerView.NO_POSITION) return;
                        if (adapter.getItemViewType(position) != 1) return;

                        View card = ((PlaceAdapter.PlaceViewHolder) viewHolder).card;

                        if (position == adapter.getOpenedPosition()) {
                            card.setTranslationX(-BUTTON_WIDTH);
                        } else {
                            card.setTranslationX(0);
                        }
                    }
                };

        new ItemTouchHelper(swipeCallback).attachToRecyclerView(recyclerView);

        firestore.collection("users").document(userId).collection("places")
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        return;
                    }
                    if (value != null) {
                        List<PlaceEntity> places = new ArrayList<>();

                        for (DocumentSnapshot doc : value.getDocuments()) {
                            PlaceEntity p = doc.toObject(PlaceEntity.class);

                            if (p != null) {
                                p.id = doc.getId();
                                places.add(p);
                            }
                        }

                        noDataAtAll = places.isEmpty();
                        adapter.submitList(places);

                        updateEmptyState(
                                emptyLayout,
                                recyclerView,
                                emptyTitle,
                                emptySubtitle
                        );

                        updateFilterChips(chipGroup);
                        updateFilterIndicator(btnFilter);
                    }
                });

        recyclerView.setOnTouchListener((v, event) -> {
            hideKeyboard(searchEdit);
            return false;
        });

        view.findViewById(R.id.horizontalScrollView)
                        .setOnTouchListener((v, event) -> {
                            hideKeyboard(searchEdit);
                            return false;
                        });

        emptyLayout.setOnClickListener(v -> hideKeyboard(searchEdit));

        //Sort
        btnSort.setOnClickListener(v -> {
            hideKeyboard(searchEdit);
            showSortDialog();
        });

        //Filter
        btnFilter.setOnClickListener(v -> {
            hideKeyboard(searchEdit);
            showFilterSheet();
        });

        //SearchView
        searchEdit.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilters(searchEdit);

                updateEmptyState(
                        emptyLayout,
                        recyclerView,
                        emptyTitle,
                        emptySubtitle
                );
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        searchLayout.setEndIconOnClickListener(v -> {
            searchEdit.setText("");
            searchEdit.clearFocus();
            hideKeyboard(searchEdit);
        });

        searchEdit.setOnEditorActionListener((v, actionId, event) -> {
            hideKeyboard(searchEdit);
            return true;
        });

        return view;
    }

    private void showSortDialog() {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());

        View view = LayoutInflater.from(requireContext())
                .inflate(R.layout.bottomsheet_sort, null);

        dialog.setContentView(view);

        MaterialRadioButton country = view.findViewById(R.id.sort_country);
        MaterialRadioButton newest = view.findViewById(R.id.sort_newest);
        MaterialRadioButton oldest = view.findViewById(R.id.sort_oldest);
        MaterialRadioButton emotion = view.findViewById(R.id.sort_emotion);

        int current = adapter.getCurrentSort();

        if (current == 0) country.setChecked(true);
        if (current == 1) newest.setChecked(true);
        if (current == 2) oldest.setChecked(true);
        if (current == 3) emotion.setChecked(true);

        country.setOnClickListener(v -> {
            adapter.sortByCountry();
            dialog.dismiss();
        });

        newest.setOnClickListener(v -> {
            adapter.sortByNewest();
            dialog.dismiss();
        });

        oldest.setOnClickListener(v -> {
            adapter.sortByOldest();
            dialog.dismiss();
        });

        emotion.setOnClickListener(v -> {
            adapter.sortByEmotion();
            dialog.dismiss();
        });

        dialog.show();
    }

    private void showFilterSheet() {
        Set<String> uniqueCountries = new HashSet<>();

        for (PlaceEntity p : adapter.getFullList()) {
            if (p.country != null && !p.country.isEmpty()) {
                uniqueCountries.add(p.country);
            }
        }

        List<String> countries = new ArrayList<>(uniqueCountries);

        FilterBottomSheet sheet = new FilterBottomSheet(
                adapter.getEmotionFilters(),
                adapter.getCountryFilters(),
                adapter.getStatusFilters(),
                countries
        );

        sheet.setListener((emotions, selectedCountries, statuses) -> {
            adapter.setEmotionFilters(emotions);
            adapter.setCountryFilters(selectedCountries);
            adapter.setStatusFilters(statuses);

            updateFilterChips(chipGroup);
            updateFilterIndicator(btnFilter);

            updateEmptyState(
                    emptyLayout,
                    recyclerView,
                    emptyTitle,
                    emptySubtitle
            );
        });

        sheet.show(getParentFragmentManager(), "FilterBottomSheet");
    }

    private void applyFilters(TextInputEditText searchEdit) {

        String searchText = searchEdit.getText() != null
                ? searchEdit.getText().toString()
                : "";

        adapter.filter(searchText);
    }

    private void hideKeyboard(View view) {
        if (view != null) {
            view.clearFocus();
            android.view.inputmethod.InputMethodManager imm =
                    (android.view.inputmethod.InputMethodManager)
                    requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);

            if (imm != null) {
                imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
            }
        }
    }

    private void updateEmptyState(
            View emptyLayout,
            RecyclerView recyclerView,
            TextView title,
            TextView subtitle
    ) {
        if (noDataAtAll) {
            emptyLayout.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);

            title.setText("No places yet");
            subtitle.setText("Tap and hold on the map to add a place and track how you felt there.");

            clearEmptyFilterChips();
            return;
        }

        if (!adapter.hasVisibleItems()) {
            emptyLayout.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);

            title.setText("No places match your filters");
            subtitle.setText("Try adjusting your filters. Current filters:");

            updateEmptyFilterChips();
            return;
        }

        emptyLayout.setVisibility(View.GONE);
        recyclerView.setVisibility(View.VISIBLE);

        clearEmptyFilterChips();
    }

    private void updateEmptyFilterChips() {
        if (emptyFiltersChipGroup == null) return;

        emptyFiltersChipGroup.removeAllViews();

        boolean hasAnyFilter =
                !adapter.getEmotionFilters().isEmpty() ||
                        !adapter.getCountryFilters().isEmpty() ||
                        !adapter.getStatusFilters().isEmpty();

        if (!hasAnyFilter) {
            emptyFiltersChipGroup.setVisibility(View.GONE);
            return;
        }

        for (String emotion : adapter.getEmotionFilters()) {
            Chip chip = createEmptyStateChip(EmotionUiUtil.getDisplayName(emotion));

            chip.setChipIconResource(EmotionUiUtil.getEmojiDrawable(emotion));
            chip.setChipIconVisible(true);
            chip.setChipIconTint(null);

            emptyFiltersChipGroup.addView(chip);
        }

        for (String country : adapter.getCountryFilters()) {
            Chip chip = createEmptyStateChip(FlagUtil.getFlagEmoji(country) + " " + country);
            emptyFiltersChipGroup.addView(chip);
        }

        for (String status : adapter.getStatusFilters()) {
            Chip chip;

            if ("VISITED".equals(status)) {
                chip = createEmptyStateChip("Visited");
                chip.setChipIconResource(R.drawable.ic_check_24);
                chip.setChipIconVisible(true);
            } else if ("WISHLISTED".equals(status)) {
                chip = createEmptyStateChip("Wishlisted");
                chip.setChipIconResource(R.drawable.ic_bookmark_24);
                chip.setChipIconVisible(true);
            } else {
                chip = createEmptyStateChip(status);
            }

            emptyFiltersChipGroup.addView(chip);
        }

        emptyFiltersChipGroup.setVisibility(View.VISIBLE);
    }

    private Chip createEmptyStateChip(String text) {
        Chip chip = new Chip(requireContext());

        chip.setText(text);
        chip.setCheckable(false);
        chip.setClickable(false);
        chip.setCloseIconVisible(false);

        chip.setChipBackgroundColor(ColorStateList.valueOf(Color.parseColor("#F7F7F7")));
        chip.setChipStrokeWidth(1f);
        chip.setChipStrokeColor(ColorStateList.valueOf(Color.parseColor("#DDDDDD")));
        chip.setTextColor(Color.parseColor("#222222"));
        chip.setTextSize(13f);
        chip.setChipCornerRadius(28f);

        chip.setMinHeight(dpToPx(36));
        chip.setEnsureMinTouchTargetSize(false);

        return chip;
    }

    private void clearEmptyFilterChips() {
        if (emptyFiltersChipGroup == null) return;

        emptyFiltersChipGroup.removeAllViews();
        emptyFiltersChipGroup.setVisibility(View.GONE);
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    private void updateFilterIndicator(ImageButton btnFilter) {

        int count =
                adapter.getEmotionFilters().size() +
                        adapter.getCountryFilters().size() +
                        adapter.getStatusFilters().size();

        if (count > 0) {
            btnFilter.setColorFilter(Color.parseColor("#9C27B0"));

            filterBadge.setVisibility(View.VISIBLE);
            filterBadge.setText(String.valueOf(count));

        } else {

            btnFilter.clearColorFilter();
            filterBadge.setVisibility(View.GONE);
        }
    }

    private void updateFilterChips(ChipGroup chipGroup) {

        chipGroup.removeAllViews();

        for (String emotion : adapter.getEmotionFilters()) {

            Chip chip = new Chip(requireContext());
            chip.setText(EmotionUiUtil.getDisplayName(emotion));
            chip.setChipIconResource(EmotionUiUtil.getEmojiDrawable(emotion));
            chip.setChipIconVisible(true);
            chip.setCloseIconVisible(true);

            chip.setChipBackgroundColor(ColorStateList.valueOf(Color.parseColor("#F7F7F7")));
            chip.setChipStrokeWidth(1f);
            chip.setChipStrokeColor(ColorStateList.valueOf(Color.parseColor("#DDDDDD")));
            chip.setTextColor(Color.parseColor("#222222"));

            chip.setTextSize(13f);

            chip.setOnCloseIconClickListener(v -> {
                Set<String> set = new HashSet<>(adapter.getEmotionFilters());
                set.remove(emotion);
                adapter.setEmotionFilters(set);

                updateFilterChips(chipGroup);

                updateEmptyState(
                        emptyLayout,
                        recyclerView,
                        emptyTitle,
                        emptySubtitle
                );
            });

            chipGroup.addView(chip);
        }

        for (String country : adapter.getCountryFilters()) {

            Chip chip = new Chip(requireContext());
            chip.setText(FlagUtil.getFlagEmoji(country) + " " + country);
            chip.setCloseIconVisible(true);

            chip.setChipBackgroundColor(ColorStateList.valueOf(Color.parseColor("#F7F7F7")));
            chip.setChipStrokeWidth(1f);
            chip.setChipStrokeColor(ColorStateList.valueOf(Color.parseColor("#DDDDDD")));
            chip.setTextColor(Color.parseColor("#222222"));

            chip.setTextSize(13f);

            chip.setOnCloseIconClickListener(v -> {

                Set<String> set = new HashSet<>(adapter.getCountryFilters());
                set.remove(country);
                adapter.setCountryFilters(set);

                updateFilterChips(chipGroup);

                updateEmptyState(
                        emptyLayout,
                        recyclerView,
                        emptyTitle,
                        emptySubtitle
                );
            });

            chipGroup.addView(chip);
        }

        for (String status : adapter.getStatusFilters()) {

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

            chip.setChipBackgroundColor(ColorStateList.valueOf(Color.parseColor("#F7F7F7")));
            chip.setChipStrokeWidth(1.5f);
            chip.setChipStrokeColor(ColorStateList.valueOf(Color.parseColor("#DDDDDD")));
            chip.setTextColor(Color.parseColor("#222222"));
            chip.setTextSize(13f);

            chip.setOnCloseIconClickListener(v -> {
                Set<String> set = new HashSet<>(adapter.getStatusFilters());
                set.remove(status);
                adapter.setStatusFilters(set);

                updateFilterChips(chipGroup);

                updateEmptyState(
                        emptyLayout,
                        recyclerView,
                        emptyTitle,
                        emptySubtitle
                );
            });

            chipGroup.addView(chip);
        }

        updateFilterIndicator(btnFilter);

        chipGroup.setVisibility(
                chipGroup.getChildCount() == 0
                        ? View.GONE : View.VISIBLE
        );
    }

}
