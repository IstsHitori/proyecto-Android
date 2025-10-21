package com.example.myapplication;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.FirebaseDatabase;

import java.util.List;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ProductViewHolder> {

    private List<Product> productList;
    private Context context;

    public ProductAdapter(List<Product> productList, Context context) {
        this.productList = productList;
        this.context = context;
    }

    @NonNull
    @Override
    public ProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_product, parent, false);
        return new ProductViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ProductViewHolder holder, int position) {
        Product product = productList.get(position);

        holder.textName.setText(product.getName());
        holder.textQuantity.setText("Cantidad: " + product.getQuantity());
        holder.textCategory.setText(product.getCategory());

        // Cargar imagen con Glide
        if (product.getImageUrl() != null && !product.getImageUrl().isEmpty()) {
            Glide.with(context)
                    .load(product.getImageUrl())
                    .placeholder(R.drawable.ic_logo_stitch)
                    .error(R.drawable.ic_logo_stitch)
                    .centerCrop()
                    .into(holder.imageProduct);
        } else {
            holder.imageProduct.setImageResource(R.drawable.ic_logo_stitch);
        }

        // Botón de opciones
        holder.buttonOptions.setOnClickListener(v -> showOptionsMenu(v, product, position));
    }

    private void showOptionsMenu(View view, Product product, int position) {
        PopupMenu popupMenu = new PopupMenu(context, view);
        popupMenu.getMenuInflater().inflate(R.menu.menu_product_options, popupMenu.getMenu());

        popupMenu.setOnMenuItemClickListener(item -> {
            int itemId = item.getItemId();

            if (itemId == R.id.action_view) {
                viewProduct(product);
                return true;
            } else if (itemId == R.id.action_edit) {
                editProduct(product);
                return true;
            } else if (itemId == R.id.action_delete) {
                showDeleteConfirmation(product, position);
                return true;
            }
            return false;
        });

        popupMenu.show();
    }

    private void viewProduct(Product product) {
        Intent intent = new Intent(context, ViewProductActivity.class);
        intent.putExtra("productId", product.getId());
        context.startActivity(intent);
    }

    private void editProduct(Product product) {
        Intent intent = new Intent(context, EditProductActivity.class);
        intent.putExtra("productId", product.getId());
        context.startActivity(intent);
    }

    private void showDeleteConfirmation(Product product, int position) {
        new AlertDialog.Builder(context)
                .setTitle("Eliminar producto")
                .setMessage("¿Estás seguro de eliminar '" + product.getName() + "'?")
                .setPositiveButton("Eliminar", (dialog, which) -> deleteProduct(product, position))
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void deleteProduct(Product product, int position) {
        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        FirebaseDatabase.getInstance().getReference()
                .child("products")
                .child(userId)
                .child(product.getId())
                .removeValue()
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(context, "Producto eliminado", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(context, "Error al eliminar", Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public int getItemCount() {
        return productList.size();
    }

    public static class ProductViewHolder extends RecyclerView.ViewHolder {
        ImageView imageProduct, buttonOptions;
        TextView textName, textQuantity, textCategory;

        public ProductViewHolder(@NonNull View itemView) {
            super(itemView);
            imageProduct = itemView.findViewById(R.id.image_product);
            textName = itemView.findViewById(R.id.text_product_name);
            textQuantity = itemView.findViewById(R.id.text_product_quantity);
            textCategory = itemView.findViewById(R.id.text_product_category);
            buttonOptions = itemView.findViewById(R.id.button_options);
        }
    }
}