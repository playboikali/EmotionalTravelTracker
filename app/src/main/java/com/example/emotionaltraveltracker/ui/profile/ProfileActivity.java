package com.example.emotionaltraveltracker.ui.profile;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import android.util.Log;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.example.emotionaltraveltracker.R;
import com.example.emotionaltraveltracker.ui.auth.LoginActivity;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.WriteBatch;
import com.google.firebase.firestore.QuerySnapshot;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

public class ProfileActivity extends AppCompatActivity {

    private FirebaseAuth auth;
    private FirebaseFirestore firestore;

    private ShapeableImageView imgProfile;
    private TextView tvUsernameHeader, tvUsernameValue, tvEmailValue;

    private String currentUsername = "";
    private String currentEmail = "";
    private String profileImageUri = "";

    private ActivityResultLauncher<PickVisualMediaRequest> pickProfileImageLauncher;
    private static final String PROFILE_PREFS = "profile_prefs";
    private static final String PROFILE_IMAGE_URI_PREFIX = "profile_image_uri_";
    private static final String TAG = "ProfileActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();

        imgProfile = findViewById(R.id.img_profile_settings);
        tvUsernameHeader = findViewById(R.id.tv_username_header);
        tvUsernameValue = findViewById(R.id.tv_username_value);
        tvEmailValue = findViewById(R.id.tv_email_value);

        findViewById(R.id.btn_back_profile).setOnClickListener(v -> finish());
        findViewById(R.id.btn_edit_photo).setOnClickListener(v -> openImagePicker());
        findViewById(R.id.row_username).setOnClickListener(v -> showUsernameSheet());
        findViewById(R.id.row_password).setOnClickListener(v -> showPasswordSheet());
        findViewById(R.id.row_logout).setOnClickListener(v -> confirmLogout());
        findViewById(R.id.row_delete_account).setOnClickListener(v -> showDeleteAccountSheet());

        pickProfileImageLauncher = registerForActivityResult(
                new ActivityResultContracts.PickVisualMedia(),
                uri -> {
                    if (uri == null) return;

                    saveProfileImage(uri);
                }
        );

        loadProfileData();
    }

    private void loadProfileData() {
        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {
            forceGoToLogin();
            return;
        }

        currentEmail = user.getEmail() == null ? "" : user.getEmail();
        tvEmailValue.setText(currentEmail);

        firestore.collection("users")
                .document(user.getUid())
                .get()
                .addOnSuccessListener(document -> {

                    currentUsername = document.getString("username");
                    profileImageUri = document.getString("profileImageUri");

                    updateUsernameViews(currentUsername);

                    if (profileImageUri != null && !profileImageUri.trim().isEmpty()) {
                        showProfileImage(profileImageUri);
                    } else {
                        showProfilePlaceholder();
                    }
                })
                .addOnFailureListener(e -> {
                    tvUsernameHeader.setText("Traveler");
                    tvUsernameValue.setText("Traveler");
                    showProfilePlaceholder();

                    Toast.makeText(this,
                            "Failed to load profile: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

    private void openImagePicker() {
        pickProfileImageLauncher.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()
        );
    }

    private void saveProfileImage(Uri uri) {
        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {
            forceGoToLogin();
            return;
        }

        if (uri == null) {
            Toast.makeText(this, "Image URI is empty.", Toast.LENGTH_SHORT).show();
            return;
        }

        String uid = user.getUid();

        try {
            File profileDir = new File(getFilesDir(), "profile_pictures");

            if (!profileDir.exists()) {
                profileDir.mkdirs();
            }

            File profileFile = new File(
                    profileDir,
                    uid + "_" + System.currentTimeMillis() + ".jpg"
            );

            InputStream inputStream = getContentResolver().openInputStream(uri);

            if (inputStream == null) {
                Toast.makeText(this, "Cannot read selected image.", Toast.LENGTH_SHORT).show();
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

            final String localImageUri = Uri.fromFile(profileFile).toString();

            profileImageUri = localImageUri;

            saveProfileUriLocally(uid, localImageUri);
            showProfileImage(localImageUri);

            Map<String, Object> updates = new HashMap<>();
            updates.put("profileImageUri", localImageUri);
            updates.put("email", user.getEmail() == null ? "" : user.getEmail());

            firestore.collection("users")
                    .document(user.getUid())
                    .set(updates, SetOptions.merge())
                    .addOnSuccessListener(unused -> {
                        showProfileImage(localImageUri);
                        Toast.makeText(this, "Profile picture updated", Toast.LENGTH_SHORT).show();
                    })
                    .addOnFailureListener(e ->
                            Toast.makeText(this,
                                    "Profile picture save failed: " + e.getMessage(),
                                    Toast.LENGTH_LONG).show()
                    );
        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(this,
                    "Image save failed: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void showUsernameSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        dialog.setContentView(R.layout.bottomsheet_edit_username);

        TextView btnSave = dialog.findViewById(R.id.btn_save_username);
        TextInputEditText editUsername = dialog.findViewById(R.id.edit_username);

        if (editUsername != null) {
            editUsername.setText(currentUsername);
        }

        if (btnSave != null) {
            btnSave.setOnClickListener(v -> {
                String newUsername = editUsername.getText() == null
                        ? ""
                        : editUsername.getText().toString().trim();

                if (newUsername.isEmpty()) {
                    Toast.makeText(this, "Username cannot be empty", Toast.LENGTH_SHORT).show();
                    return;
                }

                saveUsername(newUsername, dialog);
            });
        }

        dialog.show();
    }

    private void updateUsernameViews(String username) {
        if (username == null || username.trim().isEmpty()) {
            username = "Traveler";
        } else {
            username = username.trim();
        }

        currentUsername = username;

        tvUsernameHeader.setText(currentUsername);
        tvUsernameValue.setText(currentUsername);
    }

    private void saveUsername(String newUsername, BottomSheetDialog dialog) {
        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {
            forceGoToLogin();
            return;
        }

        final String usernameToSave = newUsername.trim();
        final String oldUsername = currentUsername;

        updateUsernameViews(usernameToSave);
        dialog.dismiss();

        Map<String, Object> updates = new HashMap<>();
        updates.put("username", usernameToSave);
        updates.put("email", user.getEmail() == null ? "" : user.getEmail());

        firestore.collection("users")
                .document(user.getUid())
                .set(updates, SetOptions.merge())
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "Username updated", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    updateUsernameViews(oldUsername);

                    Toast.makeText(this,
                            "Username update failed: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

    private void showPasswordSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        dialog.setContentView(R.layout.bottomsheet_change_password);

        TextView btnSave = dialog.findViewById(R.id.btn_save_password);
        TextInputEditText editCurrent = dialog.findViewById(R.id.edit_current_password);
        TextInputEditText editNew = dialog.findViewById(R.id.edit_new_password);
        TextInputEditText editConfirm = dialog.findViewById(R.id.edit_confirm_password);

        if (btnSave != null) {
            btnSave.setOnClickListener(v -> {
                String currentPass = editCurrent.getText() == null ? "" : editCurrent.getText().toString();
                String newPass = editNew.getText() == null ? "" : editNew.getText().toString();
                String confirmPass = editConfirm.getText() == null ? "" : editConfirm.getText().toString();

                if (currentPass.isEmpty() || newPass.isEmpty() || confirmPass.isEmpty()) {
                    Toast.makeText(this, "Fill all fields", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (newPass.length() < 6) {
                    Toast.makeText(this, "New password must be at least 6 symbols", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (!newPass.equals(confirmPass)) {
                    Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show();
                    return;
                }

                changePassword(currentPass, newPass, dialog);
            });
        }

        dialog.show();
    }

    private void changePassword(String currentPassword, String newPassword, BottomSheetDialog dialog) {
        FirebaseUser user = auth.getCurrentUser();

        if (user == null || user.getEmail() == null) {
            forceGoToLogin();
            return;
        }

        user.reauthenticate(
                EmailAuthProvider.getCredential(user.getEmail(), currentPassword)
        ).addOnSuccessListener(unused -> {
            user.updatePassword(newPassword)
                    .addOnSuccessListener(aVoid -> {
                        dialog.dismiss();
                        Toast.makeText(this, "Password changed", Toast.LENGTH_SHORT).show();
                    })
                    .addOnFailureListener(e ->
                            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                    );
        }).addOnFailureListener(e ->
                Toast.makeText(this, "Current password is incorrect", Toast.LENGTH_SHORT).show()
        );
    }

    private void confirmLogout() {
        new AlertDialog.Builder(this)
                .setTitle("Log out?")
                .setMessage("Are you sure you want to log out?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Accept", (dialog, which) -> logout())
                .show();
    }

    private void logout() {
        clearProfileCache();

        auth.signOut();

        forceGoToLogin();
    }

    private void showDeleteAccountSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        dialog.setContentView(R.layout.bottomsheet_delete_account);

        TextView btnDelete = dialog.findViewById(R.id.btn_delete_account);
        TextInputEditText editCurrent = dialog.findViewById(R.id.edit_delete_current_password);
        TextInputEditText editConfirm = dialog.findViewById(R.id.edit_delete_confirm_password);

        if (btnDelete != null) {
            btnDelete.setOnClickListener(v -> {
                String currentPass = editCurrent != null && editCurrent.getText() != null
                        ? editCurrent.getText().toString()
                        : "";

                String confirmPass = editConfirm != null && editConfirm.getText() != null
                        ? editConfirm.getText().toString()
                        : "";

                if (currentPass.isEmpty() || confirmPass.isEmpty()) {
                    Toast.makeText(this, "Fill all fields", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (!currentPass.equals(confirmPass)) {
                    Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show();
                    return;
                }

                btnDelete.setEnabled(false);
                btnDelete.setText("Deleting...");

                deleteAccountFully(currentPass, dialog, btnDelete);
            });
        }

        dialog.show();
    }

    private void resetDeleteButton(TextView btnDelete) {
        if (btnDelete != null) {
            btnDelete.setEnabled(true);
            btnDelete.setText("Delete");
        }
    }

    private void deleteAccountFully(String password, BottomSheetDialog dialog, TextView btnDelete) {
        FirebaseUser user = auth.getCurrentUser();

        if (user == null || user.getEmail() == null) {
            Log.e(TAG, "deleteAccountFully: user is null");
            resetDeleteButton(btnDelete);
            forceGoToLogin();
            return;
        }

        final String uid = user.getUid();
        final String email = user.getEmail();

        Log.d(TAG, "Delete account started for uid: " + uid);

        user.reauthenticate(
                EmailAuthProvider.getCredential(email, password)
        ).addOnCompleteListener(reauthTask -> {
            if (!reauthTask.isSuccessful()) {
                Log.e(TAG, "Reauthentication failed", reauthTask.getException());

                resetDeleteButton(btnDelete);

                Toast.makeText(
                        ProfileActivity.this,
                        "Current password is incorrect.",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            Log.d(TAG, "Reauthentication successful");

            deleteUserFirestoreData(uid,
                    () -> {
                        Log.d(TAG, "Firestore user data deleted. Deleting Auth account...");
                        finishDeleteAuthAccount(user, dialog, btnDelete);
                    },
                    errorMessage -> {
                        Log.e(TAG, "Firestore delete failed: " + errorMessage);

                        if (isFirestoreDatabaseMissing(errorMessage)) {
                            Log.w(TAG, "Firestore database is missing. Continuing with Auth account delete.");
                            finishDeleteAuthAccount(user, dialog, btnDelete);
                            return;
                        }

                        resetDeleteButton(btnDelete);

                        Toast.makeText(
                                ProfileActivity.this,
                                "Firestore delete failed: " + errorMessage,
                                Toast.LENGTH_LONG
                        ).show();
                    });
        });
    }

    private interface DeleteSuccessCallback {
        void onSuccess();
    }

    private interface  DeleteFailureCallback {
        void onFailure(String errorMessage);
    }

    private void deleteUserFirestoreData(
            String uid,
            DeleteSuccessCallback successCallback,
            DeleteFailureCallback failureCallback
    ) {
        Log.d(TAG, "Deleting Firestore data for uid: " + uid);

        firestore.collection("users")
                .document(uid)
                .collection("places")
                .get()
                .addOnCompleteListener(placesTask -> {
                    if (!placesTask.isSuccessful()) {
                        Log.e(TAG, "Could not load places collection", placesTask.getException());

                        failureCallback.onFailure(
                                placesTask.getException() != null
                                        ? placesTask.getException().getMessage()
                                        : "Could not load places collection"
                        );
                        return;
                    }

                    QuerySnapshot querySnapshot = placesTask.getResult();

                    WriteBatch batch = firestore.batch();

                    if (querySnapshot != null) {
                        for (DocumentSnapshot document : querySnapshot.getDocuments()) {
                            batch.delete(document.getReference());
                        }
                    }

                    batch.delete(
                            firestore.collection("users")
                                    .document(uid)
                    );

                    batch.commit()
                            .addOnCompleteListener(batchTask -> {
                                if (!batchTask.isSuccessful()) {
                                    Log.e(TAG, "Firestore batch delete failed", batchTask.getException());

                                    failureCallback.onFailure(
                                            batchTask.getException() != null
                                                    ? batchTask.getException().getMessage()
                                                    : "Unknown Firestore batch error"
                                    );
                                    return;
                                }

                                Log.d(TAG, "Firestore batch delete successful");

                                successCallback.onSuccess();
                            });
                });
    }

    private String getProfilePrefsKey(String uid) {
        return PROFILE_IMAGE_URI_PREFIX + uid;
    }

    private void saveProfileUriLocally(String uid, String uriString) {
        getSharedPreferences(PROFILE_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(getProfilePrefsKey(uid), uriString)
                .apply();
    }

    private void showProfileImage(String uriString) {
        if (uriString == null || uriString.trim().isEmpty()) {
            showProfilePlaceholder();
            return;
        }

        profileImageUri = uriString;

        imgProfile.setPadding(0,0,0,0);
        imgProfile.setScaleType(ImageView.ScaleType.CENTER_CROP);

        Glide.with(this).clear(imgProfile);

        Glide.with(this)
                .load(Uri.parse(uriString))
                .skipMemoryCache(true)
                .diskCacheStrategy(DiskCacheStrategy.NONE)
                .circleCrop()
                .placeholder(R.drawable.ic_profile_circle_action)
                .error(R.drawable.ic_profile_circle_action)
                .into(imgProfile);
    }

    private void showProfilePlaceholder() {
        profileImageUri = "";

        int padding = (int) (18 * getResources().getDisplayMetrics().density);

        imgProfile.setPadding(padding, padding, padding, padding);
        imgProfile.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        imgProfile.setImageResource(R.drawable.ic_profile_circle_action);
    }

    private void clearProfileCache() {
        getSharedPreferences(PROFILE_PREFS, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply();
    }

    private void deleteLocalProfileImages() {
        File profileDir = new File(getFilesDir(), "profile_pictures");

        if (!profileDir.exists()) return;

        File[] files = profileDir.listFiles();

        if (files == null) return;

        for (File file : files) {
            if (file != null && file.exists()) {
                file.delete();
            }
        }
    }

    private void finishDeleteAuthAccount(
            FirebaseUser user,
            BottomSheetDialog dialog,
            TextView btnDelete
    ) {
        user.delete()
                .addOnCompleteListener(deleteAuthTask -> {
                    if (!deleteAuthTask.isSuccessful()) {
                        Log.e(TAG, "Firebase Auth delete failed", deleteAuthTask.getException());

                        resetDeleteButton(btnDelete);

                        Toast.makeText(
                                ProfileActivity.this,
                                "Auth account delete failed: " +
                                        (deleteAuthTask.getException() != null
                                                ? deleteAuthTask.getException().getMessage()
                                                : "Unknown error"),
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    Log.d(TAG, "Firebase Auth account deleted");

                    clearProfileCache();
                    deleteLocalProfileImages();

                    if (dialog.isShowing()) {
                        dialog.dismiss();
                    }

                    Toast.makeText(
                            ProfileActivity.this,
                            "Account deleted.",
                            Toast.LENGTH_SHORT
                    ).show();

                    forceGoToLogin();
                });
    }

    private boolean isFirestoreDatabaseMissing(String errorMessage) {
        return errorMessage != null &&
                errorMessage.contains("database (default) does not exist");
    }

    private void forceGoToLogin() {
        auth.signOut();

        Intent intent = new Intent(ProfileActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);

        finishAffinity();
    }
}
