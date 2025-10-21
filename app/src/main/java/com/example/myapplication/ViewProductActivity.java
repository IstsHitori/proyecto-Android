package com.example.myapplication;

import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class ViewProductActivity extends AppCompatActivity {

    private ImageView buttonBack, imageProduct;
    private TextView textName, textDescription, textQuantity, textPrice, textCategory;
    private DatabaseReference mDatabase;
    private String productId, userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_product);

        productId = getIntent().getStringExtra("productId");
        userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        mDatabase = FirebaseDatabase.getInstance().getReference();

        // Inicializar vistas
        buttonBack = findViewById(R.id.button_back);
        imageProduct = findViewById(R.id.image_product);
        textName = findViewById(R.id.text_product_name);
        textDescription = findViewById(R.id.text_description);
        textQuantity = findViewById(R.id.text_quantity);
        textPrice = findViewById(R.id.text_price);
        textCategory = findViewById(R.id.text_category);

        buttonBack.setOnClickListener(v -> finish());

        loadProductDetails();
    }

    private void loadProductDetails() {
        mDatabase.child("products").child(userId).child(productId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot dataSnapshot) {
                        if (dataSnapshot.exists()) {
                            Product product = dataSnapshot.getValue(Product.class);
                            if (product != null) {
                                textName.setText(product.getName());
                                textDescription.setText(product.getDescription());
                                textQuantity.setText(String.valueOf(product.getQuantity()));
                                textPrice.setText("$" + String.format("%.2f", product.getPrice()));
                                textCategory.setText(product.getCategory());

                                if (product.getImageUrl() != null && !product.getImageUrl().isEmpty()) {
                                    Glide.with(ViewProductActivity.this)
                                            .load(product.getImageUrl())
                                            .placeholder(R.drawable.ic_logo_stitch)
                                            .into(imageProduct);
                                }
                            }
                        }
                    }

                    @Override
                    public void onCancelled(DatabaseError databaseError) {
                        // Manejar error
                    }
                });
    }
}