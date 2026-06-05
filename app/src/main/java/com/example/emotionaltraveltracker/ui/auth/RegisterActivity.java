package com.example.emotionaltraveltracker.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.emotionaltraveltracker.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.auth.FirebaseUser;

import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    EditText etUsername, etEmail, etPassword;
    Button btnRegister;
    private static final String TAG = "RegisterActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        mAuth = FirebaseAuth.getInstance();
        etUsername = findViewById(R.id.etUsername);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnRegister = findViewById(R.id.btnRegister);

        btnRegister.setOnClickListener(v -> register());
    }

    private void register() {
        String username = etUsername.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (username.isEmpty() || email.isEmpty() || password.length() < 6) {
            Toast.makeText(this,
                    "Fill all fields. The password must be at least 6 symbols.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        btnRegister.setEnabled(false);
        btnRegister.setText("Creating...");

        Log.d(TAG, "Starting registration for: " + email);

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, authTask -> {
                    if (!authTask.isSuccessful()) {
                        Log.e(TAG, "Auth registration failed", authTask.getException());

                        btnRegister.setEnabled(true);
                        btnRegister.setText("Create Account");

                        Toast.makeText(this,
                                "Error while registering: " +
                                        (authTask.getException() != null
                                                ? authTask.getException().getMessage()
                                                : "Unknown error"),
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    FirebaseUser createdUser = mAuth.getCurrentUser();

                    if (createdUser == null) {
                        Log.e(TAG, "Registration succeeded but currentUser is null");

                        btnRegister.setEnabled(true);
                        btnRegister.setText("Create Account");

                        Toast.makeText(this,
                                "Account created, but user is missing.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    String uid = createdUser.getUid();

                    Map<String, Object> userData = new HashMap<>();
                    userData.put("username", username);
                    userData.put("email", email);
                    userData.put("profileImageUri", "");

                    Log.d(TAG, "Saving Firestore user profile for uid: " + uid);

                    FirebaseFirestore.getInstance()
                            .collection("users")
                            .document(uid)
                            .set(userData)
                            .addOnCompleteListener(profileTask -> {
                                if (!profileTask.isSuccessful()) {
                                    Log.e(TAG, "Firestore profile save failed", profileTask.getException());

                                    createdUser.delete()
                                            .addOnCompleteListener(deleteTask -> {
                                                mAuth.signOut();

                                                btnRegister.setEnabled(true);
                                                btnRegister.setText("Create Account");

                                                if (deleteTask.isSuccessful()) {
                                                    Toast.makeText(this,
                                                            "Registration failed because profile data could not be saved. The Auth user was removed.",
                                                            Toast.LENGTH_LONG).show();
                                                } else {
                                                    Toast.makeText(this,
                                                            "Registration failed and Auth user could not be removed: " +
                                                                    (deleteTask.getException() != null
                                                                            ? deleteTask.getException().getMessage()
                                                                            : "Unknown error"),
                                                            Toast.LENGTH_LONG).show();
                                                }
                                            });

                                    return;
                                }

                                Log.d(TAG, "Registration completed successfully");

                                mAuth.signOut();

                                Toast.makeText(this,
                                        "Successfully created account! Please log in.",
                                        Toast.LENGTH_LONG).show();

                                Intent intent = new Intent(RegisterActivity.this, LoginActivity.class);
                                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                startActivity(intent);
                                finishAffinity();
                            });
                });
    }
}
