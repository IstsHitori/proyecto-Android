package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class HomeActivity extends AppCompatActivity {

    private static final String TAG = "HomeActivity";
    private RecyclerView recyclerViewProducts;
    private ProductAdapter productAdapter;
    private List<Product> productList;
    private List<Product> productListFiltered; // Lista filtrada para búsqueda
    private MaterialButton buttonAddProduct, buttonAddCategory, buttonLogout;
    private View textEmptyMessage;
    private TextInputEditText editTextSearch; // Campo de búsqueda
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;
    private String currentUserId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference();

        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            currentUserId = currentUser.getUid();
            Log.d(TAG, "Usuario actual: " + currentUserId);
        } else {
            goToLogin();
            return;
        }

        // Inicializar vistas
        recyclerViewProducts = findViewById(R.id.recycler_view_products);
        buttonAddProduct = findViewById(R.id.button_add_product);
        buttonAddCategory = findViewById(R.id.button_add_category);
        buttonLogout = findViewById(R.id.button_logout);
        textEmptyMessage = findViewById(R.id.text_empty_message);
        editTextSearch = findViewById(R.id.edit_text_search); // Inicializar campo de búsqueda

        // Configurar RecyclerView
        productList = new ArrayList<>();
        productListFiltered = new ArrayList<>();
        productAdapter = new ProductAdapter(productListFiltered, this); // Usar lista filtrada
        recyclerViewProducts.setLayoutManager(new LinearLayoutManager(this));
        recyclerViewProducts.setAdapter(productAdapter);

        // Configurar búsqueda
        setupSearch();

        // Botón agregar producto
        buttonAddProduct.setOnClickListener(v -> {
            Intent intent = new Intent(HomeActivity.this, AddProductActivity.class);
            startActivity(intent);
        });

        // Botón agregar categoría
        buttonAddCategory.setOnClickListener(v -> {
            Intent intent = new Intent(HomeActivity.this, AddCategoryActivity.class);
            startActivity(intent);
        });

        // Botón cerrar sesión
        buttonLogout.setOnClickListener(v -> {
            mAuth.signOut();
            goToLogin();
        });

        // Cargar productos
        loadProducts();
    }

    private void setupSearch() {
        editTextSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // Filtrar productos mientras el usuario escribe
                filterProducts(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
                // No necesitamos implementar esto
            }
        });
    }

    private void filterProducts(String searchText) {
        productListFiltered.clear();

        if (searchText.isEmpty()) {
            productListFiltered.addAll(productList);
        } else {
            String searchLower = searchText.toLowerCase().trim();

            for (Product product : productList) {
                // Buscar en nombre
                if (product.getName() != null &&
                        product.getName().toLowerCase().contains(searchLower)) {
                    productListFiltered.add(product);
                }
                // Buscar en categoría
                else if (product.getCategory() != null &&
                        product.getCategory().toLowerCase().contains(searchLower)) {
                    productListFiltered.add(product);
                }
                // Buscar en descripción ⭐ NUEVO
                else if (product.getDescription() != null &&
                        product.getDescription().toLowerCase().contains(searchLower)) {
                    productListFiltered.add(product);
                }
            }
        }

        updateUI();
        productAdapter.notifyDataSetChanged();
    }
    private void loadProducts() {
        Log.d(TAG, "Cargando productos para usuario: " + currentUserId);

        mDatabase.child("products").child(currentUserId)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot dataSnapshot) {
                        productList.clear();
                        productListFiltered.clear();

                        Log.d(TAG, "Datos recibidos. Existe: " + dataSnapshot.exists());

                        if (dataSnapshot.exists() && dataSnapshot.getChildrenCount() > 0) {
                            for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                                try {
                                    Product product = snapshot.getValue(Product.class);
                                    if (product != null) {
                                        product.setId(snapshot.getKey());
                                        productList.add(product);
                                        Log.d(TAG, "Producto agregado: " + product.getName());
                                    }
                                } catch (Exception e) {
                                    Log.e(TAG, "Error al parsear producto", e);
                                }
                            }

                            productListFiltered.addAll(productList);
                        }

                        updateUI();
                        productAdapter.notifyDataSetChanged();
                        Log.d(TAG, "Total productos: " + productList.size());
                    }

                    @Override
                    public void onCancelled(DatabaseError databaseError) {
                        Log.e(TAG, "Error al cargar productos: " + databaseError.getMessage());
                        textEmptyMessage.setVisibility(View.VISIBLE);
                        recyclerViewProducts.setVisibility(View.GONE);
                    }
                });
    }

    private void updateUI() {
        if (productListFiltered.isEmpty()) {
            textEmptyMessage.setVisibility(View.VISIBLE);
            recyclerViewProducts.setVisibility(View.GONE);
        } else {
            textEmptyMessage.setVisibility(View.GONE);
            recyclerViewProducts.setVisibility(View.VISIBLE);
        }
    }

    private void goToLogin() {
        Intent intent = new Intent(HomeActivity.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG, "onResume llamado");
    }
}