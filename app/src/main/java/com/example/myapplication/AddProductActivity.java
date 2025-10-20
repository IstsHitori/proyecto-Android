package com.example.myapplication;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AddProductActivity extends AppCompatActivity {

    private ImageView buttonBack;
    private TextInputEditText editTextName, editTextDescription, editTextQuantity, editTextPrice;
    private AutoCompleteTextView spinnerCategory;
    private Button buttonSave;
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;
    private String currentUserId;
    private List<String> categoryList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_product);

        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference();
        currentUserId = mAuth.getCurrentUser().getUid();

        // Inicializar vistas
        buttonBack = findViewById(R.id.button_back);
        editTextName = findViewById(R.id.edit_text_product_name);
        editTextDescription = findViewById(R.id.edit_text_description);
        editTextQuantity = findViewById(R.id.edit_text_quantity);
        editTextPrice = findViewById(R.id.edit_text_price);
        spinnerCategory = findViewById(R.id.spinner_category);
        buttonSave = findViewById(R.id.button_save);

        categoryList = new ArrayList<>();

        // Botón volver
        buttonBack.setOnClickListener(v -> finish());

        // Cargar categorías
        loadCategories();

        // Botón guardar
        buttonSave.setOnClickListener(v -> saveProduct());
    }

    private void loadCategories() {
        mDatabase.child("categories").child(currentUserId)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot dataSnapshot) {
                        categoryList.clear();

                        for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                            String categoryName = snapshot.child("name").getValue(String.class);
                            if (categoryName != null) {
                                categoryList.add(categoryName);
                            }
                        }

                        // Configurar AutoCompleteTextView
                        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                                AddProductActivity.this,
                                android.R.layout.simple_dropdown_item_1line,
                                categoryList
                        );
                        spinnerCategory.setAdapter(adapter);
                    }

                    @Override
                    public void onCancelled(DatabaseError databaseError) {
                        Toast.makeText(AddProductActivity.this,
                                "Error al cargar categorías",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void saveProduct() {
        String name = editTextName.getText().toString().trim();
        String description = editTextDescription.getText().toString().trim();
        String quantityStr = editTextQuantity.getText().toString().trim();
        String priceStr = editTextPrice.getText().toString().trim();
        String category = spinnerCategory.getText().toString().trim();

        // Validaciones
        if (TextUtils.isEmpty(name)) {
            editTextName.setError("El nombre es requerido");
            editTextName.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(quantityStr)) {
            editTextQuantity.setError("La cantidad es requerida");
            editTextQuantity.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(priceStr)) {
            editTextPrice.setError("El precio es requerido");
            editTextPrice.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(category)) {
            spinnerCategory.setError("Selecciona una categoría");
            spinnerCategory.requestFocus();
            return;
        }

        int quantity = Integer.parseInt(quantityStr);
        double price = Double.parseDouble(priceStr);

        // Crear producto
        String productId = mDatabase.child("products").child(currentUserId).push().getKey();

        Map<String, Object> productData = new HashMap<>();
        productData.put("name", name);
        productData.put("description", description);
        productData.put("quantity", quantity);
        productData.put("price", price);
        productData.put("category", category);
        productData.put("imageUrl", "");
        productData.put("userId", currentUserId);

        buttonSave.setEnabled(false);
        buttonSave.setText("Guardando...");

        mDatabase.child("products").child(currentUserId).child(productId).setValue(productData)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(AddProductActivity.this,
                                "Producto agregado exitosamente",
                                Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        buttonSave.setEnabled(true);
                        buttonSave.setText("Guardar");
                        Toast.makeText(AddProductActivity.this,
                                "Error al guardar producto",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }
}