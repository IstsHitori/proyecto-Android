package com.example.myapplication;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.bumptech.glide.Glide;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class EditProductActivity extends AppCompatActivity {

    private static final String TAG = "EditProductActivity";
    private ImageView buttonBack, imagePreview;
    private TextInputEditText editTextName, editTextDescription, editTextQuantity, editTextPrice;
    private AutoCompleteTextView spinnerCategory;
    private Button buttonSave, buttonUploadImage;
    private CardView imageContainer;
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;
    private StorageReference mStorage;
    private String currentUserId, productId;
    private List<String> categoryList;
    private Uri selectedImageUri;
    private String currentImageUrl = "";

    private final ActivityResultLauncher<Intent> imagePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    selectedImageUri = result.getData().getData();
                    imagePreview.setImageURI(selectedImageUri);
                    imagePreview.setVisibility(View.VISIBLE);
                    buttonUploadImage.setText("Cambiar imagen");
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_product);

        productId = getIntent().getStringExtra("productId");

        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference();
        mStorage = FirebaseStorage.getInstance().getReference();
        currentUserId = mAuth.getCurrentUser().getUid();

        // Inicializar vistas - AQUÍ FALTABA editTextDescription
        buttonBack = findViewById(R.id.button_back);
        editTextName = findViewById(R.id.edit_text_product_name);
        editTextDescription = findViewById(R.id.edit_text_description); // ⭐ ESTA LÍNEA FALTABA
        editTextQuantity = findViewById(R.id.edit_text_quantity);
        editTextPrice = findViewById(R.id.edit_text_price);
        spinnerCategory = findViewById(R.id.spinner_category);
        buttonSave = findViewById(R.id.button_save);
        buttonUploadImage = findViewById(R.id.button_upload_image);
        imageContainer = findViewById(R.id.image_container);
        imagePreview = findViewById(R.id.image_preview);

        categoryList = new ArrayList<>();

        buttonBack.setOnClickListener(v -> finish());
        imageContainer.setOnClickListener(v -> openImagePicker());
        buttonUploadImage.setOnClickListener(v -> openImagePicker());
        buttonSave.setOnClickListener(v -> updateProduct());

        loadCategories();
        loadProductData();
    }

    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("image/*");
        imagePickerLauncher.launch(intent);
    }

    private void loadCategories() {
        mDatabase.child("categories").child(currentUserId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot dataSnapshot) {
                        categoryList.clear();

                        for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                            String categoryName = snapshot.child("name").getValue(String.class);
                            if (categoryName != null) {
                                categoryList.add(categoryName);
                            }
                        }

                        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                                EditProductActivity.this,
                                android.R.layout.simple_dropdown_item_1line,
                                categoryList
                        );
                        spinnerCategory.setAdapter(adapter);
                    }

                    @Override
                    public void onCancelled(DatabaseError databaseError) {
                    }
                });
    }

    private void loadProductData() {
        mDatabase.child("products").child(currentUserId).child(productId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot dataSnapshot) {
                        if (dataSnapshot.exists()) {
                            Product product = dataSnapshot.getValue(Product.class);
                            if (product != null) {
                                if (editTextName != null) editTextName.setText(product.getName());
                                if (editTextDescription != null) editTextDescription.setText(product.getDescription());
                                if (editTextQuantity != null) editTextQuantity.setText(String.valueOf(product.getQuantity()));
                                if (editTextPrice != null) editTextPrice.setText(String.valueOf(product.getPrice()));
                                if (spinnerCategory != null) spinnerCategory.setText(product.getCategory(), false);

                                currentImageUrl = product.getImageUrl();
                                if (currentImageUrl != null && !currentImageUrl.isEmpty() && imagePreview != null) {
                                    Glide.with(EditProductActivity.this)
                                            .load(currentImageUrl)
                                            .into(imagePreview);
                                    imagePreview.setVisibility(View.VISIBLE);
                                    if (buttonUploadImage != null) buttonUploadImage.setText("Cambiar imagen");
                                }
                            }
                        }
                    }

                    @Override
                    public void onCancelled(DatabaseError databaseError) {
                        Toast.makeText(EditProductActivity.this,
                                "Error al cargar producto",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void updateProduct() {
        String name = editTextName.getText().toString().trim();
        String description = editTextDescription.getText().toString().trim();
        String quantityStr = editTextQuantity.getText().toString().trim();
        String priceStr = editTextPrice.getText().toString().trim();
        String category = spinnerCategory.getText().toString().trim();

        if (TextUtils.isEmpty(name) || TextUtils.isEmpty(quantityStr) ||
                TextUtils.isEmpty(priceStr) || TextUtils.isEmpty(category)) {
            Toast.makeText(this, "Completa todos los campos", Toast.LENGTH_SHORT).show();
            return;
        }

        int quantity = Integer.parseInt(quantityStr);
        double price = Double.parseDouble(priceStr);

        buttonSave.setEnabled(false);
        buttonSave.setText("Actualizando...");

        if (selectedImageUri != null) {
            uploadImageAndUpdate(name, description, quantity, price, category);
        } else {
            updateProductInDatabase(name, description, quantity, price, category, currentImageUrl);
        }
    }

    private void uploadImageAndUpdate(String name, String description, int quantity, double price, String category) {
        String imageId = UUID.randomUUID().toString();
        StorageReference imageRef = mStorage.child("products/" + currentUserId + "/" + imageId + ".jpg");

        imageRef.putFile(selectedImageUri)
                .addOnSuccessListener(taskSnapshot -> {
                    imageRef.getDownloadUrl().addOnSuccessListener(uri -> {
                        String imageUrl = uri.toString();
                        updateProductInDatabase(name, description, quantity, price, category, imageUrl);
                    });
                })
                .addOnFailureListener(e -> {
                    buttonSave.setEnabled(true);
                    buttonSave.setText("Actualizar");
                    Toast.makeText(this, "Error al subir imagen", Toast.LENGTH_SHORT).show();
                });
    }

    private void updateProductInDatabase(String name, String description, int quantity, double price, String category, String imageUrl) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("name", name);
        updates.put("description", description);
        updates.put("quantity", quantity);
        updates.put("price", price);
        updates.put("category", category);
        updates.put("imageUrl", imageUrl);

        mDatabase.child("products").child(currentUserId).child(productId)
                .updateChildren(updates)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Producto actualizado", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    buttonSave.setEnabled(true);
                    buttonSave.setText("Actualizar");
                    Toast.makeText(this, "Error al actualizar", Toast.LENGTH_SHORT).show();
                });
    }
}