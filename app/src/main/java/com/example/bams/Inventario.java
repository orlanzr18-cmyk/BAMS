package com.example.bams;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanner;
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Inventario extends AppCompatActivity {

    RecyclerView rvInventario;
    ProductoAdapter adapter;
    TextInputEditText etBuscar;
    TextInputLayout tilBuscar;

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

        // Barra de búsqueda: la tabla se filtra mientras se escribe
        etBuscar = findViewById(R.id.etBuscar);
        tilBuscar = findViewById(R.id.tilBuscar);
        etBuscar.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.filtrar(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        // Ícono de cámara: escanea el código de barra y lo escribe en el buscador
        tilBuscar.setEndIconOnClickListener(v -> escanearCodigo());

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

    // ---------- CÁMARA ----------
    private void escanearCodigo() {
        GmsBarcodeScannerOptions opciones = new GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(
                        Barcode.FORMAT_EAN_13,
                        Barcode.FORMAT_EAN_8,
                        Barcode.FORMAT_UPC_A,
                        Barcode.FORMAT_UPC_E,
                        Barcode.FORMAT_CODE_128,
                        Barcode.FORMAT_CODE_39)
                .build();

        GmsBarcodeScanner scanner = GmsBarcodeScanning.getClient(this, opciones);
        scanner.startScan()
                .addOnSuccessListener(barcode -> {
                    String valor = barcode.getRawValue();
                    if (valor != null) {
                        etBuscar.setText(valor); // el TextWatcher filtra la tabla solo
                        etBuscar.setSelection(valor.length());

                        if (adapter.getCantidadMostrada() == 0) {
                            Toast.makeText(this,
                                    "No hay un producto con ese código", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(this,
                        "No se pudo abrir la cámara: " + e.getMessage(),
                        Toast.LENGTH_LONG).show());
    }

    // ---------- DATOS ----------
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
                adapter.setDatos(productos, stock); // respeta el texto que haya en el buscador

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