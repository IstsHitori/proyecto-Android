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

public class AddProductActivity extends AppCompatActivity {

    private static final String TAG = "AddProductActivity";
    private ImageView buttonBack, imagePreview;
    private TextInputEditText editTextName, editTextDescription, editTextQuantity, editTextPrice;
    private AutoCompleteTextView spinnerCategory;
    private Button buttonSave, buttonUploadImage;
    private CardView imageContainer;
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;
    private StorageReference mStorage;
    private String currentUserId;
    private List<String> categoryList;
    private Uri selectedImageUri;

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
        setContentView(R.layout.activity_add_product);

        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference();
        mStorage = FirebaseStorage.getInstance().getReference();
        currentUserId = mAuth.getCurrentUser().getUid();

        // Inicializar vistas
        buttonBack = findViewById(R.id.button_back);
        editTextName = findViewById(R.id.edit_text_product_name);
        editTextDescription = findViewById(R.id.edit_text_description);
        editTextQuantity = findViewById(R.id.edit_text_quantity);
        editTextPrice = findViewById(R.id.edit_text_price);
        spinnerCategory = findViewById(R.id.spinner_category);
        buttonSave = findViewById(R.id.button_save);
        buttonUploadImage = findViewById(R.id.button_upload_image);
        imageContainer = findViewById(R.id.image_container);
        imagePreview = findViewById(R.id.image_preview);

        categoryList = new ArrayList<>();

        // Botón volver
        buttonBack.setOnClickListener(v -> finish());

        // Click en contenedor de imagen
        imageContainer.setOnClickListener(v -> openImagePicker());
        buttonUploadImage.setOnClickListener(v -> openImagePicker());

        // Cargar categorías
        loadCategories();

        // Botón guardar
        buttonSave.setOnClickListener(v -> saveProduct());
    }

    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("image/*");
        imagePickerLauncher.launch(intent);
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

        buttonSave.setEnabled(false);
        buttonSave.setText("Guardando...");

        if (selectedImageUri != null) {
            uploadImageAndSaveProduct(name, description, quantity, price, category);
        } else {
            saveProductToDatabase(name, description, quantity, price, category, "");
        }
    }

    private void uploadImageAndSaveProduct(String name, String description, int quantity, double price, String category) {
        String imageId = UUID.randomUUID().toString();
        StorageReference imageRef = mStorage.child("products/" + currentUserId + "/" + imageId + ".jpg");

        imageRef.putFile(selectedImageUri)
                .addOnSuccessListener(taskSnapshot -> {
                    imageRef.getDownloadUrl().addOnSuccessListener(uri -> {
                        String imageUrl = uri.toString();
                        saveProductToDatabase(name, description, quantity, price, category, imageUrl);
                    });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error al subir imagen", e);
                    buttonSave.setEnabled(true);
                    buttonSave.setText("Guardar");
                    Toast.makeText(this, "Error al subir imagen: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void saveProductToDatabase(String name, String description, int quantity, double price, String category, String imageUrl) {
        String productId = mDatabase.child("products").child(currentUserId).push().getKey();

        Map<String, Object> productData = new HashMap<>();
        productData.put("name", name);
        productData.put("description", description);
        productData.put("quantity", quantity);
        productData.put("price", price);
        productData.put("category", category);
        productData.put("imageUrl", imageUrl);
        productData.put("userId", currentUserId);

        mDatabase.child("products").child(currentUserId).child(productId).setValue(productData)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(AddProductActivity.this, "Producto agregado", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    buttonSave.setEnabled(true);
                    buttonSave.setText("Guardar");
                    Toast.makeText(AddProductActivity.this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}