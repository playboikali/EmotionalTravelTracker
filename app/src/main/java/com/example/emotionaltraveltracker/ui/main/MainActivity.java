package com.example.emotionaltraveltracker.ui.main;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.example.emotionaltraveltracker.R;
import com.example.emotionaltraveltracker.data.local.entity.PlaceEntity;
import com.example.emotionaltraveltracker.ui.auth.LoginActivity;
import com.example.emotionaltraveltracker.ui.list.PlacesFragment;
import com.example.emotionaltraveltracker.ui.map.MapFragment;
import com.example.emotionaltraveltracker.ui.stats.StatsFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class MainActivity extends AppCompatActivity implements PlacesFragment.OnPlaceSelectedListener {

    private PlaceEntity pendingPlace;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();

        if (currentUser == null) {
            forceGoToLogin();
            return;
        }

        FirebaseApp.initializeApp(this);

        setContentView(R.layout.activity_main);

        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);

        bottomNav.setOnItemSelectedListener(item -> {
            Fragment selectedFragment = null;
            int id = item.getItemId();

            if (id == R.id.nav_map) {
                MapFragment mapFragment = new MapFragment();
                if (pendingPlace !=null) {
                    Bundle args = new Bundle();
                    args.putSerializable("place", pendingPlace);
                    mapFragment.setArguments(args);
                    pendingPlace = null;
                }
                selectedFragment = mapFragment;
            } else if (id == R.id.nav_list) {
                selectedFragment = new PlacesFragment();
            } else if (id == R.id.nav_stats) {
                selectedFragment = new StatsFragment();
            }

            if (selectedFragment != null) {
                getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container, selectedFragment)
                        .commit();
            }
            return true;
        });

        bottomNav.setSelectedItemId(R.id.nav_stats);
    }

    @Override
    protected void onStart() {
        super.onStart();

        verifyLoggedUserProfile();
    }

    @Override
    public void onPlaceSelected(PlaceEntity place) {
        pendingPlace = place;

        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);
        bottomNav.setSelectedItemId(R.id.nav_map);
    }

    private void verifyLoggedUserProfile() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) {
            forceGoToLogin();
            return;
        }

        FirebaseFirestore.getInstance()
                .collection("users")
                .document(user.getUid())
                .get()
                .addOnSuccessListener(document -> {
                    if (!document.exists()) {
                        FirebaseAuth.getInstance().signOut();
                        forceGoToLogin();
                    }
                })
                .addOnFailureListener(e -> {
                    FirebaseAuth.getInstance().signOut();
                    forceGoToLogin();
                });
    }

    private void forceGoToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finishAffinity();
    }
}
