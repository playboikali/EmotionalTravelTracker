package com.example.emotionaltraveltracker.ui.stats;


import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Shader;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.ArrayAdapter;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListPopupWindow;
import android.widget.TextView;
import android.webkit.WebChromeClient;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.example.emotionaltraveltracker.R;
import com.example.emotionaltraveltracker.data.local.entity.PlaceEntity;
import com.example.emotionaltraveltracker.ui.gallery.GalleryActivity;
import com.example.emotionaltraveltracker.ui.map.FlagUtil;
import com.example.emotionaltraveltracker.ui.map.ImagePagerAdapter;
import com.example.emotionaltraveltracker.ui.map.ImageViewerActivity;
import com.example.emotionaltraveltracker.ui.profile.ProfileActivity;
import com.example.emotionaltraveltracker.ui.util.EmotionUiUtil;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.ArrayList;
import java.util.Collections;

public class StatsFragment extends Fragment {

    private FirebaseFirestore firestore;
    private FirebaseAuth auth;

    private ListenerRegistration placesListener;

    private WebView mapWebView, continentMapWebView;
    private String currentMapData = "[['Country', 'Status']]";
    private TextView tvVisitedCount, tvWishlistCount, tvCountriesCount, tvNoEmotions, tvNoVisitedPlaces, tvNoWishlistedPlaces, tvTotalPlacesCount, tvVisitedPlacesCount, tvSelectedContinent, tvBannerEmpty, tvUsernameStats;
    private LinearProgressIndicator progressPlaces;
    private LinearLayout layoutEmotionsContainer, layoutCountriesContainer, layoutWishlistContainer, continentsSelector;
    private ImageView btnToggleCountries, btnToggleWishlist, imgProfilePhoto, imgBannerPlaceholder;
    private ImageButton btnProfileSettings;
    private boolean isCountriesExpanded = false;
    private boolean isWishlistExpanded = false;
    private String currentRegion = "150";
    private String profileImageUri;
    private ViewPager2 bannerPager;
    private View profileAvatarCard;
    private Set<String> lastVisitedSet = new HashSet<>();
    private Set<String> lastWishlistSet = new HashSet<>();
    private Map<String, Integer> visitedCountryCounts = new HashMap<>();
    private Map<String, Integer> wishlistCountryCounts = new HashMap<>();

    private final List<Uri> bannerImages = new ArrayList<>();
    private final Handler bannerHandler = new Handler(Looper.getMainLooper());
    private Runnable bannerRunnable;
    private ActivityResultLauncher<PickVisualMediaRequest> pickProfileImageLauncher;
    private static final String PROFILE_PREFS = "profile_prefs";
    private static final String PROFILE_IMAGE_URI_PREFIX = "profile_image_uri_";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_stats, container, false);

        firestore = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        initializeViews(view);
        setupClickListeners();
        setupBannerClick();


        pickProfileImageLauncher = registerForActivityResult(
                new ActivityResultContracts.PickVisualMedia(),
                uri -> {
                    if (uri == null) {
                        Toast.makeText(requireContext(), "No image selected", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    saveProfilePicture(uri);
                }
        );

        loadProfilePhoto();
        loadUsername();

        return view;
    }

    private void initializeViews(View view) {
        mapWebView = view.findViewById(R.id.map_webview);
        continentMapWebView = view.findViewById(R.id.continent_map_webview);

        tvVisitedCount = view.findViewById(R.id.tv_visited_count);
        tvWishlistCount = view.findViewById(R.id.tv_wishlist_count);
        tvCountriesCount = view.findViewById(R.id.tv_countries_count);
        tvTotalPlacesCount = view.findViewById(R.id.tv_total_places_count);
        tvVisitedPlacesCount = view.findViewById(R.id.tv_visited_places_count);
        tvNoEmotions = view.findViewById(R.id.tv_no_emotions);
        tvNoVisitedPlaces = view.findViewById(R.id.tv_no_visited_places);
        tvNoWishlistedPlaces = view.findViewById(R.id.tv_no_wishlisted_places);
        tvSelectedContinent = view.findViewById(R.id.tv_selected_continent);

        continentsSelector = view.findViewById(R.id.continents_selector);

        progressPlaces = view.findViewById(R.id.progress_places);

        layoutEmotionsContainer = view.findViewById(R.id.layout_emotions_container);
        layoutCountriesContainer = view.findViewById(R.id.layout_countries_container);
        layoutWishlistContainer = view.findViewById(R.id.layout_wishlist_countries_container);

        btnToggleCountries = view.findViewById(R.id.btn_toggle_countries);
        btnToggleWishlist = view.findViewById(R.id.btn_toggle_wishlist_countries);

        bannerPager = view.findViewById(R.id.banner_pager);
        imgBannerPlaceholder = view.findViewById(R.id.img_banner_placeholder);
        profileAvatarCard = view.findViewById(R.id.profile_avatar_card);
        imgProfilePhoto = view.findViewById(R.id.img_profile_photo);
        tvBannerEmpty = view.findViewById(R.id.tv_banner_empty);

        tvUsernameStats = view.findViewById(R.id.tv_username_stats);
        btnProfileSettings = view.findViewById(R.id.btn_profile_settings);

        profileAvatarCard.setOnClickListener(v -> showProfilePictureSheet());

        setupWebView(mapWebView, false);
        setupWebView(continentMapWebView, true);

        mapWebView.loadDataWithBaseURL("https://www.gstatic.com", getMapHtmlCode(), "text/html", "UTF-8", null);
        continentMapWebView.loadDataWithBaseURL("https://www.gstatic.com", getMapHtmlCode(), "text/html", "UTF-8", null);

        continentsSelector.setOnClickListener(v -> {

            String[] continents = {"Europe", "Asia", "Africa", "North America", "South America", "Oceania"};
            final String[] regionCodes = {"150", "142", "002", "021", "005", "009"};

            ListPopupWindow popup = new ListPopupWindow(requireContext());

            ArrayAdapter<String> adapter = new ArrayAdapter<>(
                    requireContext(),
                    R.layout.item_continent_dropdown,
                    R.id.tv_continent,
                    continents
            );

            popup.setAdapter(adapter);
            popup.setAnchorView(continentsSelector);
            popup.setBackgroundDrawable(
                    ContextCompat.getDrawable(requireContext(), R.drawable.dropdown_menu_background)
            );
            popup.setWidth(400);
            popup.setModal(true);

            popup.setOnItemClickListener((parent, viewPopup, position, id) -> {

                tvSelectedContinent.setText(continents[position]);
                currentRegion = regionCodes[position];

                updateContinentMap(lastVisitedSet, lastWishlistSet);

                popup.dismiss();
            });

            popup.show();
        });
    }

    private void loadUsername() {
        if (auth == null || auth.getCurrentUser() == null) return;
        if (firestore == null) return;

        String uid = auth.getCurrentUser().getUid();

        firestore.collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(document -> {
                    if (!isAdded() || tvUsernameStats == null) return;

                    String username = document.getString("username");

                    if (username == null || username.trim().isEmpty()) {
                        tvUsernameStats.setText("Traveler");
                    } else {
                        tvUsernameStats.setText(username.trim());
                    }
                })
                .addOnFailureListener(e -> {
                    if (!isAdded() || tvUsernameStats == null) return;
                    tvUsernameStats.setText("Traveler");
                });
    }

    private void setupBannerClick() {
        bannerPager.setOnClickListener(v -> {
            if (bannerImages.isEmpty()) return;
            openGallery();
        });

        if (imgBannerPlaceholder != null) {
            imgBannerPlaceholder.setOnClickListener(v -> {
                Toast.makeText(requireContext(), "Add place photos to see them here.", Toast.LENGTH_SHORT).show();
            });
        }
    }

    private void bindBannerAdapter() {
        ImagePagerAdapter adapter = new ImagePagerAdapter(bannerImages, false);
        adapter.setOnImageClickListener((sharedView, images, position) -> {
            ArrayList<String> uriStrings = new ArrayList<>();
            for (Uri uri : bannerImages) {
                uriStrings.add(uri.toString());
            }

            Intent intent = new Intent(requireContext(), GalleryActivity.class);
            intent.putStringArrayListExtra("images", uriStrings);
            startActivity(intent);
        });
        bannerPager.setAdapter(adapter);
        startBannerAutoScroll();
    }
    private void openGallery() {
        if (bannerImages.isEmpty()) return;

        ArrayList<String> uriStrings = new ArrayList<>();
        for (Uri uri : bannerImages) {
            uriStrings.add(uri.toString());
        }

        Intent intent = new Intent(requireContext(), GalleryActivity.class);
        intent.putStringArrayListExtra("images", uriStrings);
        startActivity(intent);
    }

    private void updateBannerImages(List<PlaceEntity> places) {
        bannerImages.clear();

        for (PlaceEntity place : places) {
            if (place.getImageUriList() != null) {
                bannerImages.addAll(place.getImageUriList());
            }
        }

        if (bannerImages.isEmpty()) {
            stopBannerAutoScroll();

            bannerPager.setVisibility(View.GONE);
            bannerPager.setAdapter(null);

            imgBannerPlaceholder.setVisibility(View.VISIBLE);
            tvBannerEmpty.setVisibility(View.VISIBLE);

        } else {
            imgBannerPlaceholder.setVisibility(View.GONE);
            tvBannerEmpty.setVisibility(View.GONE);

            bannerPager.setVisibility(View.VISIBLE);
            bindBannerAdapter();
        }
    }

    private void showProfilePictureSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        View view = LayoutInflater.from(requireContext())
                .inflate(R.layout.bottom_sheet_profile_picture, null, false);

        dialog.setContentView(view);

        LinearLayout actionViewProfile = view.findViewById(R.id.action_view_profile);
        LinearLayout actionSelectProfile = view.findViewById(R.id.action_select_profile);

        boolean hasProfilePhoto = profileImageUri != null && !profileImageUri.isEmpty();

        if (hasProfilePhoto) {
            actionViewProfile.setVisibility(View.VISIBLE);
            actionViewProfile.setOnClickListener(v -> {
                dialog.dismiss();
                openProfilePictureFullscreen();
            });
        }

        actionSelectProfile.setOnClickListener(v -> {
            dialog.dismiss();
            pickProfileImageLauncher.launch(
                    new PickVisualMediaRequest.Builder()
                            .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                            .build()
            );
        });

        dialog.show();
    }

    private void openProfilePictureFullscreen() {
        if (profileImageUri == null || profileImageUri.isEmpty()) return;

        ArrayList<String> images = new ArrayList<>();
        images.add(profileImageUri);

        Intent intent = new Intent(requireContext(), ImageViewerActivity.class);
        intent.putStringArrayListExtra("images", images);
        intent.putExtra("clicked_position", 0);
        startActivity(intent);
    }

    private boolean isFragmentReady() {
        return isAdded() && getContext() != null && getView() != null;
    }

    private String getProfilePrefsKey(String uid) {
        return PROFILE_IMAGE_URI_PREFIX + uid;
    }

    private void saveProfileUriLocally(String uid, String uriString) {
        if (!isFragmentReady()) return;

        requireContext()
                .getSharedPreferences(PROFILE_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(getProfilePrefsKey(uid), uriString)
                .apply();
    }

    private void showProfileImage(String uriString) {
        if (!isFragmentReady()) return;
        if (uriString == null || uriString.isEmpty()) return;

        profileImageUri = uriString;

        imgProfilePhoto.setTag(uriString);
        imgProfilePhoto.setVisibility(View.VISIBLE);
        imgProfilePhoto.setScaleType(ImageView.ScaleType.CENTER_CROP);
        imgProfilePhoto.setPadding(0,0,0,0);

        Glide.with(requireContext()).clear(imgProfilePhoto);

        Glide.with(requireContext())
                .load(Uri.parse(uriString))
                .skipMemoryCache(true)
                .diskCacheStrategy(DiskCacheStrategy.NONE)
                .centerCrop()
                .into(imgProfilePhoto);
    }

    private void showProfilePlaceholder() {
        if (!isFragmentReady()) return;

        profileImageUri = null;

        imgProfilePhoto.setTag(null);
        imgProfilePhoto.setVisibility(View.VISIBLE);
        imgProfilePhoto.setScaleType(ImageView.ScaleType.CENTER_INSIDE);

        int padding = (int) (22 * getResources().getDisplayMetrics().density);
        imgProfilePhoto.setPadding(padding, padding, padding, padding);
        imgProfilePhoto.setImageResource(R.drawable.ic_profile_circle_action);
    }

    private void saveProfilePicture(Uri uri) {
        if (!isFragmentReady()) return;

        if (auth == null || auth.getCurrentUser() == null) {
            Toast.makeText(requireContext(), "User is not logged in.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (uri == null) {
            Toast.makeText(requireContext(), "Image URI is empty.", Toast.LENGTH_SHORT).show();
            return;
        }

        String uid = auth.getCurrentUser().getUid();

        try {
            File profileDir = new File(requireContext().getFilesDir(), "profile_pictures");

            if (!profileDir.exists()) {
                profileDir.mkdirs();
            }

            File profileFile = new File(profileDir, uid + "_" + System.currentTimeMillis() + ".jpg");

            InputStream inputStream = requireContext()
                    .getContentResolver()
                    .openInputStream(uri);

            if (inputStream == null) {
                Toast.makeText(requireContext(), "Cannot read selected image.", Toast.LENGTH_SHORT).show();
                return;
            }

            FileOutputStream outputStream = new FileOutputStream(profileFile);

            byte[] buffer = new byte[4096];
            int bytesRead;

            while ((bytesRead = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }

            outputStream.flush();
            outputStream.close();
            inputStream.close();

            String localImageUri = Uri.fromFile(profileFile).toString();

            saveProfileUriLocally(uid, localImageUri);

            showProfileImage(localImageUri);

            Map<String, Object> updates = new HashMap<>();
            updates.put("profileImageUri", localImageUri);

            firestore.collection("users")
                    .document(uid)
                    .set(updates, com.google.firebase.firestore.SetOptions.merge())
                    .addOnSuccessListener(unused -> {
                        if (!isFragmentReady()) return;
                        Toast.makeText(requireContext(), "Profile picture saved.", Toast.LENGTH_SHORT).show();
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(requireContext(),
                                "Firestore save failed: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    });
        } catch (IOException e) {
            e.printStackTrace();
            if (isFragmentReady()) {
                Toast.makeText(requireContext(),
                        "Image save failed: " + e.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void startBannerAutoScroll() {
        stopBannerAutoScroll();

        bannerRunnable = new Runnable() {
            @Override
            public void run() {
                if (bannerPager.getAdapter() == null) return;

                int count = bannerPager.getAdapter().getItemCount();
                if (count <= 1) return;

                int next = (bannerPager.getCurrentItem() + 1) % count;
                bannerPager.setCurrentItem(next, true);

                bannerHandler.postDelayed(this, 3500);
            }
        };

        bannerHandler.postDelayed(bannerRunnable, 3500);
    }

    private void stopBannerAutoScroll() {
        if (bannerRunnable != null) {
            bannerHandler.removeCallbacks(bannerRunnable);
        }
    }

    private void loadProfilePhoto() {
        if (auth == null || firestore == null) return;
        if (auth.getCurrentUser() == null) return;
        if (!isAdded() || getContext() == null) return;

        String uid = auth.getCurrentUser().getUid();

        showProfilePlaceholder();

        firestore.collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!isFragmentReady()) return;

                    if (!snapshot.exists()) {
                        showProfilePlaceholder();
                        return;
                    }

                    String firestoreUri = snapshot.getString("profileImageUri");

                    if (firestoreUri != null && !firestoreUri.trim().isEmpty()) {
                        saveProfileUriLocally(uid, firestoreUri);
                        showProfileImage(firestoreUri);
                    } else {
                        showProfilePlaceholder();
                    }
                })
                .addOnFailureListener(e -> {
                    if (!isFragmentReady()) return;

                    Log.e("StatsFragment", "Load profile picture failed", e);
                    showProfilePlaceholder();
                });
    }

    private void setupWebView(WebView webView, boolean isContinent) {
        WebSettings webSettings = webView.getSettings();
        webSettings.setJavaScriptEnabled(true);
        webSettings.setDomStorageEnabled(true);

        webView.setBackgroundColor(Color.TRANSPARENT);
        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null);

        webView.setWebChromeClient(new WebChromeClient());

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);

                if (!lastVisitedSet.isEmpty() || !lastWishlistSet.isEmpty()) {
                    if (isContinent) {
                        updateContinentMap(lastVisitedSet, lastWishlistSet);
                    } else {
                        updateMap(lastVisitedSet, lastWishlistSet);
                    }
                }
            }
        });
    }

    private void setupClickListeners() {
        btnToggleCountries.setOnClickListener(v -> {
            isCountriesExpanded = !isCountriesExpanded;
            renderVisitedCountries(visitedCountryCounts);
        });

        btnToggleWishlist.setOnClickListener(v -> {
            isWishlistExpanded = !isWishlistExpanded;
            renderWishlistedCountries(wishlistCountryCounts);
        });

        btnProfileSettings.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), ProfileActivity.class);
            startActivity(intent);
        });
    }

    @Override
    public void onStart() {
        super.onStart();

        if (auth == null || auth.getCurrentUser() == null) {
            return;
        }

        loadData();
    }

    @Override
    public void onResume() {
        super.onResume();

        if (auth == null || auth.getCurrentUser() == null) {
            return;
        }

        loadProfilePhoto();
        loadUsername();
    }

    private void loadData() {

        if (placesListener != null) {
            placesListener.remove();
            placesListener = null;
        }

        String userId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
        if (userId == null) return;

        placesListener = firestore.collection("users")
                .document(userId)
                .collection("places")
                .addSnapshotListener((value, error) -> {
                    if (value != null) {
                        List<PlaceEntity> places = value.toObjects(PlaceEntity.class);
                        updateBannerImages(places);
                        calculateStatistics(places);
                    }
                });
    }

    private String getCountryCodeForMap(PlaceEntity place) {
        if (place == null) return "";

        if (place.countryCode != null && !place.countryCode.trim().isEmpty()) {
            return place.countryCode.trim().toUpperCase(Locale.ROOT);
        }

        return countryNameToIsoCode(place.country);
    }

    private String countryNameToIsoCode(String countryName) {
        if (countryName == null) return "";

        String country = countryName.trim();

        if (country.isEmpty()) return "";

        switch (country.toLowerCase(Locale.ROOT)) {
            case "north macedonia":
            case "macedonia":
            case "republic of north macedonia":
                return "MK";

            case "bulgaria":
                return "BG";

            case "serbia":
                return "RS";

            case "united states":
            case "united states of america":
            case "usa":
                return "US";

            case "germany":
                return "DE";

            case "greece":
                return "GR";

            case "turkey":
            case "türkiye":
                return "TR";

            case "romania":
                return "RO";

            case "croatia":
                return "HR";

            case "albania":
                return "AL";

            case "kosovo":
                return "XK";

            case "bosnia and herzegovina":
                return "BA";

            case "montenegro":
                return "ME";

            case "italy":
                return "IT";

            case "france":
                return "FR";

            case "spain":
                return "ES";

            case "united kingdom":
            case "uk":
            case "great britain":
                return "GB";

            default:
                return country;
        }
    }

    private void calculateStatistics(List<PlaceEntity> places) {
        int visitedCount = 0;
        int wishlistCount = 0;

        Set<String> visitedSet = new HashSet<>();
        Set<String> wishlistSet = new HashSet<>();
        Map<String, Integer> totalEmotionCounts = new HashMap<>();
        Map<String, Integer> visitedEmotionCounts = new HashMap<>();
        Map<String, Integer> wishlistEmotionCounts = new HashMap<>();
        int maxEmotionCount = 0;

        visitedCountryCounts.clear();
        wishlistCountryCounts.clear();

        for (PlaceEntity place : places) {
            String countryName = (place.country != null) ? place.country.trim() : "";
            String countryCodeForMap = getCountryCodeForMap(place);

            if (place.isVisited) {
                visitedCount++;

                if (!countryName.isEmpty()) {
                    visitedCountryCounts.put(
                            countryName,
                            visitedCountryCounts.getOrDefault(countryName, 0) + 1
                    );
                }

                if (!countryCodeForMap.isEmpty()) {
                    visitedSet.add(countryCodeForMap);
                }

            } else {
                wishlistCount++;

                if (!countryName.isEmpty()) {
                    wishlistCountryCounts.put(
                            countryName,
                            wishlistCountryCounts.getOrDefault(countryName, 0) + 1
                    );
                }

                if (!countryCodeForMap.isEmpty()) {
                    wishlistSet.add(countryCodeForMap);
                }
            }

            if (place.emotion != null && !place.emotion.trim().isEmpty()) {
                String cleanE = place.emotion.trim().toLowerCase();
                cleanE = cleanE.substring(0, 1).toUpperCase() + cleanE.substring(1);

                int totalCount = totalEmotionCounts.getOrDefault(cleanE, 0) + 1;

                totalEmotionCounts.put(cleanE, totalCount);

                maxEmotionCount = Math.max(maxEmotionCount, totalCount);

                if (place.isVisited) {
                    visitedEmotionCounts.put(cleanE, visitedEmotionCounts.getOrDefault(cleanE, 0) + 1);
                } else {
                    wishlistEmotionCounts.put(cleanE, wishlistEmotionCounts.getOrDefault(cleanE, 0) + 1);
                }
            }
        }

        tvVisitedCount.setText("Visited: " + visitedCount);
        tvWishlistCount.setText("Wishlisted: " + wishlistCount);
        tvVisitedPlacesCount.setText(String.valueOf(visitedCount));
        tvCountriesCount.setText(String.valueOf(visitedSet.size()));

        int total = visitedCount + wishlistCount;
        tvTotalPlacesCount.setText(String.valueOf(total));

        tvTotalPlacesCount.post(() -> {
            float width = tvTotalPlacesCount.getPaint().measureText(tvTotalPlacesCount.getText().toString());
            float height = tvTotalPlacesCount.getTextSize();

            Shader textShader = new android.graphics.LinearGradient(
                    0, 0, width, height,
                    new int[]{
                            Color.parseColor("#9C27B0"),
                            Color.parseColor("#FF9800")
                    },
                    new float[]{0.5f, 0.7f},
                    Shader.TileMode.CLAMP);

            tvTotalPlacesCount.getPaint().setShader(textShader);
            tvTotalPlacesCount.invalidate();
        });

        if (total > 0) {
            progressPlaces.setProgress((int) (((float) visitedCount / total) * 100), true);
        } else {
            progressPlaces.setProgress(0, true);
        }

        updateMap(visitedSet, wishlistSet);
        updateContinentMap(visitedSet, wishlistSet);
        updateEmotionsChart(totalEmotionCounts, visitedEmotionCounts, wishlistEmotionCounts, maxEmotionCount);
        renderVisitedCountries(visitedCountryCounts);
        renderWishlistedCountries(wishlistCountryCounts);
    }

    private String formatMapData(Set<String> visitedCodes, Set<String> wishlistCodes) {
        StringBuilder jsArray = new StringBuilder("[['Country', 'Status']");

        for (String countryCode : visitedCodes) {
            String safeCode =
                    countryCode.replace("'", "\\'")
                            .replace("\"", "\\\"")
                            .replace("\n", " ")
                            .replace("\r", "");

            jsArray.append(", ['").append(safeCode).append("', 2]");
        }

        for (String countryCode : wishlistCodes) {
            if (!visitedCodes.contains(countryCode)) {
                String safeCode =
                        countryCode.replace("'", "\\'")
                                .replace("\"", "\\\"")
                                .replace("\n", " ")
                                .replace("\r", "");

                jsArray.append(", ['").append(safeCode).append("', 1]");
            }
        }

        jsArray.append("]");

        return jsArray.toString();
    }

    private void updateMap(Set<String> visited, Set<String> wishlist) {
        this.lastVisitedSet = visited;
        this.lastWishlistSet = wishlist;

        String dataJson = formatMapData(visited, wishlist);

        Log.d("StatsFragment", "World map data: " + dataJson);

        String jsCommand = "javascript:if(typeof updateMap === 'function') { updateMap(" + dataJson + ", 'world'); }";
        mapWebView.evaluateJavascript(jsCommand, null);
    }
    private void updateContinentMap(Set<String> visited, Set<String> wishlist) {
        this.lastVisitedSet = visited;
        this.lastWishlistSet = wishlist;

        String dataJson = formatMapData(visited, wishlist);

        Log.d("StatsFragment", "Contintent map data: " + dataJson);

        String jsCommand = "javascript:if(typeof updateMap === 'function') { updateMap(" + dataJson + ", '" + currentRegion + "'); }";
        continentMapWebView.evaluateJavascript(jsCommand, null);
    }
    private void updateEmotionsChart(Map<String, Integer> totalEmotionCounts,
                                     Map<String, Integer> visitedEmotionCounts,
                                     Map<String, Integer> wishlistEmotionCounts,
                                     int maxCount) {
        layoutEmotionsContainer.removeAllViews();

        if (totalEmotionCounts.isEmpty()) {
            setSectionEmptyState(true, layoutEmotionsContainer, tvNoEmotions);
            return;
        }

        setSectionEmptyState(false, layoutEmotionsContainer, tvNoEmotions);

        List<Map.Entry<String, Integer>> sortedEmotions = new ArrayList<>(totalEmotionCounts.entrySet());
        sortedEmotions.sort((e1, e2) -> e2.getValue().compareTo(e1.getValue()));

        for (int i = 0; i < sortedEmotions.size(); i++) {
            Map.Entry<String, Integer> entry = sortedEmotions.get(i);
            String emotionName = entry.getKey();
            int totalCount = entry.getValue();

            int visitedCount = visitedEmotionCounts.getOrDefault(emotionName, 0);
            int wishlistCount = wishlistEmotionCounts.getOrDefault(emotionName, 0);

            View emotionView = LayoutInflater.from(getContext()).inflate(R.layout.item_emotion_stat, layoutEmotionsContainer, false);

            TextView tvName = emotionView.findViewById(R.id.tv_emotion_name);
            TextView tvCount = emotionView.findViewById(R.id.tv_emotion_count);
            ImageView imgEmoji = emotionView.findViewById(R.id.tv_emotion_emoji);
            View viewVisited = emotionView.findViewById(R.id.view_emotion_visited);
            View viewWishlist = emotionView.findViewById(R.id.view_emotion_wishlist);

            tvCount.setText(String.valueOf(totalCount));
            EmotionUiUtil.applyEmoji(imgEmoji, emotionName);
            tvName.setText(EmotionUiUtil.getDisplayName(emotionName));

            int maxHeightPx = (int) TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP, 100, getResources().getDisplayMetrics());

            int wishlistHeightPx = (int) (((float) wishlistCount / maxCount) * maxHeightPx);
            int visitedHeightPx = (int) (((float) visitedCount / maxCount) * maxHeightPx);

            ViewGroup.LayoutParams wlParams = viewWishlist.getLayoutParams();
            wlParams.height = wishlistHeightPx;
            viewWishlist.setLayoutParams(wlParams);

            ViewGroup.LayoutParams visParams = viewVisited.getLayoutParams();
            visParams.height = visitedHeightPx;
            viewVisited.setLayoutParams(visParams);

            layoutEmotionsContainer.addView(emotionView);

        }
    }

    private void renderVisitedCountries(Map<String, Integer> counts) {

        int indicatorColor = android.graphics.Color.parseColor("#9C27B0");
        int trackColor = android.graphics.Color.parseColor("#4D9C27B0");

        renderGenericCountryList(
                counts,
                layoutCountriesContainer,
                tvNoVisitedPlaces,
                btnToggleCountries,
                isCountriesExpanded,
                indicatorColor,
                trackColor
        );
    }

    private void renderWishlistedCountries(Map<String, Integer> counts) {

        int indicatorColor = android.graphics.Color.parseColor("#FF9800");
        int trackColor = android.graphics.Color.parseColor("#4DFF9800");

        renderGenericCountryList(counts,
                layoutWishlistContainer,
                tvNoWishlistedPlaces,
                btnToggleWishlist,
                isWishlistExpanded,
                indicatorColor,
                trackColor
        );
    }

    private void renderGenericCountryList(
            Map<String, Integer> counts,
            LinearLayout container,
            TextView emptyTextView,
            ImageView toggleBtn,
            boolean isExpanded,
            int indicatorColor,
            int trackColor
    ) {
        container.removeAllViews();

        if (counts.isEmpty()) {
            setSectionEmptyState(true, container, emptyTextView);
            toggleBtn.setVisibility(View.GONE);
            return;
        }

        setSectionEmptyState(false, container, emptyTextView);

        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(counts.entrySet());
        Collections.sort(sorted, (e1, e2) -> e2.getValue().compareTo(e1.getValue()));

        if (sorted.size() > 4) {
            toggleBtn.setVisibility(View.VISIBLE);
            toggleBtn.setImageResource(isExpanded ?
                    android.R.drawable.arrow_up_float : android.R.drawable.arrow_down_float);
        } else {
            toggleBtn.setVisibility(View.GONE);
        }

        int limit = isExpanded ? sorted.size() : Math.min(4, sorted.size());

        int max = 0;

        for (int count : counts.values()) {
            if (count > max) {
                max = count;
            }
        }

        for (int i = 0; i < limit; i++) {
            Map.Entry<String, Integer> entry = sorted.get(i);

            View row = LayoutInflater
                    .from(requireContext())
                    .inflate(R.layout.item_country_stat, container, false);

            ((TextView) row.findViewById(R.id.tv_country_flag))
                    .setText(FlagUtil.getFlagEmoji(entry.getKey()));

            ((TextView) row.findViewById(R.id.tv_country_name))
                    .setText(entry.getKey());

            ((TextView) row.findViewById(R.id.tv_country_count))
                    .setText(String.valueOf(entry.getValue()));

            LinearProgressIndicator progress = row.findViewById(R.id.progress_country);

            progress.setProgress((int) (((float) entry.getValue() / max) * 100), true);
            progress.setIndicatorColor(indicatorColor);
            progress.setTrackColor(trackColor);

            container.addView(row);
        }
    }

    private void setSectionEmptyState(
            boolean isEmpty,
            View contentContainer,
            TextView emptyTextView
    ) {
        contentContainer.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        emptyTextView.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
    }

    private String getMapHtmlCode() {
        return getBaseMapHtml(false);
    }

    private String getBaseMapHtml(boolean isContinent) {
        String initialRegion = isContinent ? currentRegion : "world";
        return "<html><head>" +
                "<style>html, body { width: 100%; height: 100%; margin: 0; padding: 0; overflow: hidden; background-color: transparent; }</style>" +
                "<script type=\"text/javascript\" src=\"https://www.gstatic.com/charts/loader.js\"></script>" +
                "<script type=\"text/javascript\">" +
                "  google.charts.load('current', {'packages':['geochart']});" +
                "  var currentData = [['Country', 'Status']];" +
                "  var currentRegion = '" + initialRegion + "';" +
                "  " +
                "  function updateMap(dataArray, regionCode) {" +
                "    currentData = dataArray;" +
                "    if(regionCode) currentRegion = regionCode;" +
                "    drawChart();" +
                "  }" +
                "  " +
                "  function drawChart() {" +
                "    if (typeof google === 'undefined' || !google.visualization) return;" +
                "    var data = google.visualization.arrayToDataTable(currentData);" +
                "    var options = {" +
                "      region: currentRegion," +
                "      resolution: 'countries'," +
                "      displayMode: 'regions'," +
                "      colorAxis: {colors: ['#FF9800', '#9C27B0'], minValue: 1, maxValue: 2}," +
                "      backgroundColor: 'transparent'," +
                "      datalessRegionColor: '#ECECEC'," +
                "      defaultColor: 'transparent'," +
                "      legend: 'none'," +
                "      tooltip: {trigger: 'none'}" +
                "    };" +
                "    var chart = new google.visualization.GeoChart(document.getElementById('regions_div'));" +
                "    chart.draw(data, options);" +
                "  }" +
                "  " +
                "  google.charts.setOnLoadCallback(drawChart);" + // Рисувай веднага щом библиотеката е готова
                "</script></head><body>" +
                "  <div id=\"regions_div\" style=\"width:100%; height:100%;\"></div>" +
                "</body></html>";
    }

    @Override
    public void onDestroyView() {
        stopBannerAutoScroll();

        imgProfilePhoto = null;
        imgBannerPlaceholder = null;
        bannerPager = null;
        profileAvatarCard = null;

        super.onDestroyView();
    }

    @Override
    public void onStop() {
        super.onStop();
        if (placesListener != null) {
            placesListener.remove();
        }
    }
}
