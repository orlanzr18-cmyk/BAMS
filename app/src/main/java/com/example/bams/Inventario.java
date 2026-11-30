package com.example.bams;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Inventario extends AppCompatActivity {

    RecyclerView rvInventario;
    ProductoAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_inventario);

        // Lista de productos (el "DGV")
        rvInventario = findViewById(R.id.rvInventario);
        rvInventario.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ProductoAdapter();
        rvInventario.setAdapter(adapter);

        // Volver al menú principal
        findViewById(R.id.btnVolver2).setOnClickListener(v -> finish());

        // Agregar producto -> activity_agregar_producto
        findViewById(R.id.btnAgregarProducto).setOnClickListener(v ->
                startActivity(new Intent(Inventario.this, Agregar_Producto.class)));

        // Modificar producto -> necesita una fila seleccionada; se manda su id
        findViewById(R.id.btnModificarProducto).setOnClickListener(v -> {
            ProductoItem p = adapter.getSeleccionado();
            if (p == null) {
                Toast.makeText(Inventario.this,
                        "Selecciona un producto de la tabla", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent i = new Intent(Inventario.this, Modificar_Producto.class);
            i.putExtra("id", p.getId());
            startActivity(i);
        });
    }

    // onResume (no onCreate) para que la tabla se refresque al volver de Agregar/Modificar
    @Override
    protected void onResume() {
        super.onResume();
        cargarProductos();
    }

    private void cargarProductos() {
        BamsDatos.listarProductos(new Resultado<List<ProductoItem>>() {
            @Override
            public void onExito(List<ProductoItem> productos) {
                cargarStock(productos);
            }

            @Override
            public void onError(String mensaje) {
                Toast.makeText(Inventario.this, mensaje, Toast.LENGTH_LONG).show();
            }
        });
    }

    // El stock vive en otra tabla (Inventario): se arma un mapa productoId -> cantidad
    private void cargarStock(List<ProductoItem> productos) {
        BamsDatos.listarInventario(new Resultado<List<InventarioItem>>() {
            @Override
            public void onExito(List<InventarioItem> inventario) {
                Map<Integer, Integer> stock = new HashMap<>();
                for (InventarioItem i : inventario) {
                    stock.put(i.getProductoId(), i.getCantidad());
                }
                adapter.setDatos(productos, stock);

                if (productos.isEmpty()) {
                    Toast.makeText(Inventario.this, "No hay productos registrados", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onError(String mensaje) {
                // Si falla el stock igual se muestran los productos
                adapter.setDatos(productos, new HashMap<>());
                Toast.makeText(Inventario.this, mensaje, Toast.LENGTH_LONG).show();
            }
        });
    }
}