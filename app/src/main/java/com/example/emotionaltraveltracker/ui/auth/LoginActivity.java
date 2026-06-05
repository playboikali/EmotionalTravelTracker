package com.example.emotionaltraveltracker.ui.auth;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.emotionaltraveltracker.ui.main.MainActivity;
import com.example.emotionaltraveltracker.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class LoginActivity extends AppCompatActivity{

    private FirebaseAuth mAuth;
    EditText etEmail, etPassword;
    Button btnLogin;
    TextView tvRegister;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mAuth = FirebaseAuth.getInstance();

        if(mAuth.getCurrentUser() != null) {
            checkExistingUserProfile();
            return;
        }

        setContentView(R.layout.activity_login);
        initializeLoginViews();
    }

    private void initializeLoginViews() {
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvRegister = findViewById(R.id.tvRegister);

        btnLogin.setOnClickListener(v -> login());

        tvRegister.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class))
        );
    }

    private void checkExistingUserProfile() {
        if (mAuth.getCurrentUser() == null) {
            setContentView(R.layout.activity_login);
            return;
        }

        String uid = mAuth.getCurrentUser().getUid();

        FirebaseFirestore.getInstance()
                .collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        startActivity(new Intent(this, MainActivity.class));
                        finish();
                    } else {
                        mAuth.signOut();
                        Toast.makeText(this,
                                "This account no longer exists.",
                                Toast.LENGTH_LONG).show();

                        setContentView(R.layout.activity_login);
                        initializeLoginViews();
                    }
                })
                .addOnFailureListener(e -> {
                    mAuth.signOut();
                    setContentView(R.layout.activity_login);
                    initializeLoginViews();
                });
    }

    private void verifyProfileAfterLogin() {
        if (mAuth.getCurrentUser() == null) return;

        String uid = mAuth.getCurrentUser().getUid();

        FirebaseFirestore.getInstance()
                .collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        startActivity(new Intent(this, MainActivity.class));
                        finish();
                    } else {
                        mAuth.signOut();

                        Toast.makeText(this,
                                "This account was deleted or has no profile data.",
                                Toast.LENGTH_LONG).show();
                    }
                })
                .addOnFailureListener(e -> {
                    mAuth.signOut();

                    Toast.makeText(this,
                            "Could not verify account.",
                            Toast.LENGTH_LONG).show();
                });
    }

    private void login() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        mAuth.signInWithEmailAndPassword(email, password)
                        .addOnCompleteListener(this, task -> {
                            if (task.isSuccessful()) {
                                verifyProfileAfterLogin();
                            } else {
                                Toast.makeText(LoginActivity.this,
                                        "Error while logging in.",
                                        Toast.LENGTH_SHORT).show();
                            }
                        });

    }
}
