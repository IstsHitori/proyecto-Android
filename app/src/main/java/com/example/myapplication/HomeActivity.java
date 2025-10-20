package com.example.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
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
    private MaterialButton buttonAddProduct, buttonAddCategory, buttonLogout;
    private View textEmptyMessage;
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

        // Configurar RecyclerView
        productList = new ArrayList<>();
        productAdapter = new ProductAdapter(productList, this);
        recyclerViewProducts.setLayoutManager(new LinearLayoutManager(this));
        recyclerViewProducts.setAdapter(productAdapter);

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

    private void loadProducts() {
        Log.d(TAG, "Cargando productos para usuario: " + currentUserId);

        mDatabase.child("products").child(currentUserId)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot dataSnapshot) {
                        productList.clear();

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
                            textEmptyMessage.setVisibility(View.GONE);
                            recyclerViewProducts.setVisibility(View.VISIBLE);
                        } else {
                            Log.d(TAG, "No hay productos");
                            textEmptyMessage.setVisibility(View.VISIBLE);
                            recyclerViewProducts.setVisibility(View.GONE);
                        }

                        productAdapter.notifyDataSetChanged();
                        Log.d(TAG, "Total productos: " + productList.size());
                    }

                    @Override
                    public void onCancelled(DatabaseError databaseError) {
                        Log.e(TAG, "Error al cargar productos: " + databaseError.getMessage());
                        //textEmptyMessage.setText("Error al cargar productos\nVerifica tu conexión");
                        textEmptyMessage.setVisibility(View.VISIBLE);
                        recyclerViewProducts.setVisibility(View.GONE);
                    }
                });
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