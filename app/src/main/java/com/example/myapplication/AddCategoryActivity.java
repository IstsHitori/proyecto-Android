package com.example.myapplication;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;

public class AddCategoryActivity extends AppCompatActivity {

    private static final String TAG = "AddCategoryActivity";
    private ImageView buttonBack;
    private TextInputEditText editTextCategoryName;
    private Button buttonCreateCategory;
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;
    private String currentUserId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_category);

        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference();

        if (mAuth.getCurrentUser() != null) {
            currentUserId = mAuth.getCurrentUser().getUid();
            Log.d(TAG, "Usuario actual: " + currentUserId);
        } else {
            Toast.makeText(this, "Error: No hay usuario autenticado", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Inicializar vistas
        buttonBack = findViewById(R.id.button_back);
        editTextCategoryName = findViewById(R.id.edit_text_category_name);
        buttonCreateCategory = findViewById(R.id.button_create_category);

        // Botón volver
        buttonBack.setOnClickListener(v -> finish());

        // Botón crear categoría
        buttonCreateCategory.setOnClickListener(v -> createCategory());
    }

    private void createCategory() {
        String categoryName = editTextCategoryName.getText().toString().trim();

        // Validación
        if (TextUtils.isEmpty(categoryName)) {
            editTextCategoryName.setError("El nombre de la categoría es requerido");
            editTextCategoryName.requestFocus();
            return;
        }

        // Crear categoría
        String categoryId = mDatabase.child("categories").child(currentUserId).push().getKey();

        if (categoryId == null) {
            Toast.makeText(this, "Error al generar ID de categoría", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> categoryData = new HashMap<>();
        categoryData.put("name", categoryName);
        categoryData.put("userId", currentUserId);

        buttonCreateCategory.setEnabled(false);
        buttonCreateCategory.setText("Creando...");

        Log.d(TAG, "Creando categoría: " + categoryName + " para usuario: " + currentUserId);

        mDatabase.child("categories").child(currentUserId).child(categoryId).setValue(categoryData)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Categoría creada exitosamente");
                    Toast.makeText(AddCategoryActivity.this,
                            "Categoría creada: " + categoryName,
                            Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error al crear categoría", e);
                    buttonCreateCategory.setEnabled(true);
                    buttonCreateCategory.setText("Crear categoría");
                    Toast.makeText(AddCategoryActivity.this,
                            "Error: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }
}