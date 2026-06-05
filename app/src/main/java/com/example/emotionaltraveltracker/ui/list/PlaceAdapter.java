package com.example.emotionaltraveltracker.ui.list;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.emotionaltraveltracker.R;
import com.example.emotionaltraveltracker.data.local.entity.PlaceEntity;
import com.example.emotionaltraveltracker.ui.util.EmotionUiUtil;
import com.example.emotionaltraveltracker.ui.map.FlagUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class PlaceAdapter extends RecyclerView.Adapter<PlaceAdapter.PlaceViewHolder> {

    public interface OnPlaceClickListener {
        void onPlaceClick(PlaceEntity place);
    }

    private List<Object> items = new ArrayList<>();
    private static final int TYPE_HEADER = 0;
    private static final int TYPE_PLACE = 1;
    private String currentQuery = "";
    private Set<String> emotionFilter = new HashSet<>();
    private Set<String> countryFilter = new HashSet<>();
    private Set<String> statusFilter = new HashSet<>();
    private Map<String, Boolean> expandedStates = new HashMap<>();
    private Map<String, List<PlaceEntity>> groupedData = new LinkedHashMap<>();
    private List<PlaceEntity> fullList = new ArrayList<>();
    private final OnPlaceClickListener listener;
    private final OnDeleteClickListener deleteListener;
    private int openedPosition = -1;
    private int currentSort = 0;

    public interface OnDeleteClickListener {
        void onDeleteClick(PlaceEntity place);
    }

    public PlaceAdapter(OnPlaceClickListener listener,
                        OnDeleteClickListener deleteListener) {
        this.listener = listener;
        this.deleteListener = deleteListener;
    }

    public void submitList(List<PlaceEntity> list) {

        fullList.clear();

        if (list != null) {
            fullList.addAll(list);
        }

        openedPosition = -1;

        applyFilter();
    }

    public Object getItem(int position) {
        return items.get(position);
    }

    private void rebuildGroupedData(List<PlaceEntity> source) {

        groupedData.clear();

        Map<String, Long> earliest = new HashMap<>();

        for (PlaceEntity place : source) {

            String country = place.country == null ? "Unknown" : place.country;

            if (!groupedData.containsKey(country)) {
                groupedData.put(country, new ArrayList<>());
            }

            groupedData.get(country).add(place);

            if (!earliest.containsKey(country) || place.timestamp < earliest.get(country)) {
                earliest.put(country, place.timestamp);
            }
        }

        if (currentSort == 2) {
            List<Map.Entry<String, List<PlaceEntity>>> entries =
                    new ArrayList<>(groupedData.entrySet());

            entries.sort((a, b) ->
                    Long.compare(
                            earliest.get(a.getKey()),
                            earliest.get(b.getKey())
                    )
            );

            groupedData.clear();

            for (Map.Entry<String, List<PlaceEntity>> e : entries) {
                groupedData.put(e.getKey(), e.getValue());
            }
        }

        rebuildVisibleItems();
    }

    private void rebuildVisibleItems() {

        items.clear();

        for (String country : groupedData.keySet()) {
            items.add(country);

            if (!expandedStates.containsKey(country)) {
                expandedStates.put(country, true);
            }

            if (expandedStates.get(country)) {
                items.addAll(groupedData.get(country));
            }
        }

        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public PlaceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_HEADER){
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_country_header, parent, false);
            return new PlaceViewHolder(view);
        } else {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_place, parent, false);
            return new PlaceViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull PlaceViewHolder holder, int position) {

        if (getItemViewType(position) == TYPE_HEADER){
            String country = (String) items.get(position);
            holder.tvCountryHeader.setText(FlagUtil.getFlagEmoji(country) + " " + country);

            Boolean state = expandedStates.getOrDefault(country, true);

            if (state == null) {
                expandedStates.put(country, true);
                state = true;
            }

            holder.tvArrow.setRotation(state ? 180f : 0f);

            holder.itemView.setOnClickListener(v -> {

                int headerPosition = holder.getAdapterPosition();

                if(headerPosition == RecyclerView.NO_POSITION) return;

                boolean currentState = expandedStates.get(country);
                boolean newState = !currentState;

                expandedStates.put(country,newState);

                if (currentState) {
                    collapseCountry(country,headerPosition);
                } else {
                    expandCountry(country,headerPosition);
                }

                animateArrow(holder.tvArrow, newState);
            });

        } else {
            PlaceEntity place = (PlaceEntity) items.get(position);

            EmotionUiUtil.applyEmoji(holder.tvEmotionIcon, place.emotion);
            holder.tvEmotion.setText(EmotionUiUtil.getDisplayName(place.emotion));

            if (place.isVisited) {
                holder.imgVisitState.setImageResource(R.drawable.ic_check_24);
                holder.imgVisitState.setColorFilter(Color.GREEN);
            } else {
                holder.imgVisitState.setImageResource(R.drawable.ic_bookmark_24);
                holder.imgVisitState.setColorFilter(Color.YELLOW);
            }

            String location = "";

            if (place.locality != null && !place.locality.isEmpty()) {
                location += place.locality;
            }

            holder.tvLocation.setText(
                    location.isEmpty() ? "Unknown location" : location
            );

            holder.tvNote.setText(
                    place.note == null || place.note.isEmpty()
                            ? "No notes" : place.note
            );

            holder.card.setOnClickListener(v -> {

                if (openedPosition != -1) {
                    closeOpenItem();
                    return;
                }

                listener.onPlaceClick(place);
            });

            if (position == openedPosition && openedPosition < items.size()) {
                holder.card.setTranslationX(-220f);
            } else {
                holder.card.setTranslationX(0);
            }

            holder.deleteBackground.setOnClickListener(v -> deleteListener.onDeleteClick(place));

            holder.deleteButton.setOnClickListener(v -> {
                deleteListener.onDeleteClick(place);
            });
        }
    }

    private void collapseCountry(String country, int headerPosition) {

        int removePosition = headerPosition + 1;
        int removedCount = 0;

        while (removePosition < items.size() && getItemViewType(removePosition) == TYPE_PLACE) {
            items.remove(removePosition);
            removedCount++;
        }

        if (removedCount > 0) {
            notifyItemRangeRemoved(headerPosition + 1, removedCount);
        }
    }

    private void expandCountry(String country, int headerPosition) {

        List<PlaceEntity> places = groupedData.get(country);
        if(places == null || places.isEmpty()) return;

        int insertPosition = headerPosition + 1;

        items.addAll(insertPosition, places);

        notifyItemRangeInserted(insertPosition, places.size());
    }

    private void animateArrow(TextView arrow, boolean expand) {

        float targetRotation = expand ? 180f : 0f;

        arrow.animate().cancel();

        arrow.animate()
                .rotation(targetRotation)
                .setDuration(200)
                .start();
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    @Override
    public int getItemViewType(int position) {
        if (items.get(position) instanceof String) {
            return TYPE_HEADER;
        } else {
            return TYPE_PLACE;
        }
    }

    public void filter(String query) {
        currentQuery = query == null ? "" : query.toLowerCase().trim();
        applyFilter();
    }

    public void setEmotionFilters(Set<String> emotions) {
        emotionFilter.clear();
        emotionFilter.addAll(emotions);
        applyFilter();
    }

    public void setCountryFilters(Set<String> countries) {
        countryFilter.clear();
        countryFilter.addAll(countries);
        applyFilter();
    }

    public void setStatusFilters(Set<String> statuses) {
        statusFilter.clear();

        if (statuses != null) {
            statusFilter.addAll(statuses);
        }

        applyFilter();
    }

    public Set<String> getEmotionFilters() {
        return emotionFilter;
    }

    public Set<String> getCountryFilters() {
        return countryFilter;
    }
    public Set<String> getStatusFilters() { return statusFilter; }

    public void clearFilters() {
        emotionFilter.clear();
        countryFilter.clear();
        statusFilter.clear();
        applyFilter();
    }

    public void applyFilter() {

        List<PlaceEntity> filtered = new ArrayList<>();

        for (PlaceEntity place : fullList) {

                boolean matchesQuery =
                                (place.country != null && place.country.toLowerCase().contains(currentQuery)) ||
                                (place.locality != null && place.locality.toLowerCase().contains(currentQuery)) ||
                                (place.note != null && place.note.toLowerCase().contains(currentQuery));

            boolean matchesEmotion =
                    emotionFilter.isEmpty() ||
                            (place.emotion != null && emotionFilter.contains(place.emotion));

            boolean matchesCountry =
                    countryFilter.isEmpty() ||
                            (place.country != null && countryFilter.contains(place.country));

            boolean matchesStatus =
                    statusFilter.isEmpty() ||
                            (place.isVisited && statusFilter.contains("VISITED")) ||
                            (!place.isVisited && statusFilter.contains("WISHLISTED"));

            if (matchesQuery && matchesEmotion && matchesCountry && matchesStatus) {
                    filtered.add(place);
                }
        }

        if (currentSort == 0) {
           filtered.sort((a,b) -> {
               String ca = a.country == null ? "" : a.country;
               String cb = b.country == null ? "" : b.country;
               return ca.compareToIgnoreCase(cb);
           });
        }

        if (currentSort == 1) {
            filtered.sort((a, b) -> Long.compare(b.timestamp, a.timestamp));
        }

        if (currentSort == 2) {
            filtered.sort((a, b) -> Long.compare(a.timestamp, b.timestamp));
        }

        if (currentSort == 3) {
            filtered.sort((a, b) -> {
                String ea = a.emotion == null ? "" : a.emotion;
                String eb = b.emotion == null ? "" : b.emotion;
                return ea.compareToIgnoreCase(eb);
            });
        }

        rebuildGroupedData(filtered);

    }

    public void sortByCountry() {
        currentSort = 0;
        applyFilter();
    }
    public void sortByNewest() {
        currentSort = 1;
        applyFilter();
    }

    public void sortByOldest() {
        currentSort = 2;
        applyFilter();
    }
    public void sortByEmotion() {
        currentSort = 3;
        applyFilter();
    }

    static class PlaceViewHolder extends RecyclerView.ViewHolder {
        TextView tvLocation;
        TextView tvEmotion;
        TextView tvNote;
        TextView tvCountryHeader;
        TextView tvArrow;
        ImageView tvEmotionIcon;
        ImageView imgVisitState;
        View card;
        View deleteButton;
        View deleteBackground;

        PlaceViewHolder(@NonNull View itemView) {
            super(itemView);
            tvEmotionIcon = itemView.findViewById(R.id.tv_emotion_icon);
            tvLocation = itemView.findViewById(R.id.tv_location);
            tvEmotion = itemView.findViewById(R.id.tv_emotion);
            tvNote = itemView.findViewById(R.id.tv_note);
            tvCountryHeader = itemView.findViewById(R.id.tv_country_header);
            tvArrow = itemView.findViewById(R.id.tv_arrow);
            imgVisitState = itemView.findViewById(R.id.img_visit_state);
            card = itemView.findViewById(R.id.place_card);
            deleteButton = itemView.findViewById(R.id.delete_icon);
            deleteBackground = itemView.findViewById(R.id.delete_background);
        }
    }

    public boolean hasVisibleItems() {
        return !groupedData.isEmpty();
    }

    public int getCurrentSort() {
        return currentSort;
    }

    public void closeOpenItem() {
        if (openedPosition != -1) {
            notifyItemChanged(openedPosition);
            openedPosition = -1;
        }
    }

    public int getOpenedPosition() {
        return openedPosition;
    }

    public void setOpenedPosition(int position) {
        openedPosition = position;
    }
    public List<PlaceEntity> getFullList() { return fullList; }

}
