package com.example.bams;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanner;
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning;

import java.util.List;

public class Agregar_Producto extends AppCompatActivity {

    private TextInputEditText etNombre, etDescripcion, etCodigoBarra, etPrecio, etStock;
    private TextInputLayout tilCodigoBarra;
    private View btnGuardar;

    private final Validacion val = new Validacion();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_agregar_producto);

        etNombre = findViewById(R.id.etNombre);
        etDescripcion = findViewById(R.id.etDescripcion);
        etCodigoBarra = findViewById(R.id.etCodigoBarra);
        etPrecio = findViewById(R.id.etPrecio);
        etStock = findViewById(R.id.etStock);
        tilCodigoBarra = findViewById(R.id.tilCodigoBarra);
        btnGuardar = findViewById(R.id.btnGuardarProducto);

        findViewById(R.id.btnVolver).setOnClickListener(v -> finish());

        // Ícono de cámara dentro del campo "Código de barra"
        tilCodigoBarra.setEndIconOnClickListener(v -> escanearCodigo());

        btnGuardar.setOnClickListener(v -> guardar());
    }

    // ---------- CÁMARA ----------
    // Usa el escáner de Google (Play Services): no necesita permiso de cámara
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
                        etCodigoBarra.setText(valor);
                        etCodigoBarra.setError(null);
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(this,
                        "No se pudo abrir la cámara: " + e.getMessage(),
                        Toast.LENGTH_LONG).show());
    }

    // ---------- GUARDAR ----------
    private void guardar() {
        boolean nombreOk = val.vacio(etNombre, "El nombre es obligatorio");
        boolean precioOk = val.mayorACero(etPrecio, "El precio es obligatorio", "El precio debe ser mayor a cero");
        boolean stockOk = val.vacio(etStock, "El stock es obligatorio");

        if (!nombreOk || !precioOk || !stockOk) {
            return;
        }

        String nombre = etNombre.getText().toString().trim();
        String descTxt = etDescripcion.getText().toString().trim();
        String codigoTxt = etCodigoBarra.getText().toString().trim();

        double precio;
        int stock;
        try {
            precio = Double.parseDouble(etPrecio.getText().toString().trim().replace(",", "."));
            stock = Integer.parseInt(etStock.getText().toString().trim());
        } catch (NumberFormatException e) {
            etStock.setError("Ingrese un número entero válido");
            return;
        }

        String descripcion = descTxt.isEmpty() ? null : descTxt;
        String codigo = codigoTxt.isEmpty() ? null : codigoTxt;

        btnGuardar.setEnabled(false);

        // El código de barra no se puede repetir: se revisa antes de guardar
        if (codigo == null) {
            crear(nombre, descripcion, precio, null, stock);
            return;
        }

        BamsDatos.buscarProductoPorCodigo(codigo, new Resultado<List<ProductoItem>>() {
            @Override
            public void onExito(List<ProductoItem> existentes) {
                if (!existentes.isEmpty()) {
                    btnGuardar.setEnabled(true);
                    etCodigoBarra.setError("Ya existe un producto con ese código");
                    return;
                }
                crear(nombre, descripcion, precio, codigo, stock);
            }

            @Override
            public void onError(String mensaje) {
                btnGuardar.setEnabled(true);
                Toast.makeText(Agregar_Producto.this, mensaje, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void crear(String nombre, String descripcion, double precio, String codigo, int stock) {
        BamsDatos.crearProductoConStock(nombre, descripcion, precio, codigo, stock,
                new Resultado<Boolean>() {
                    @Override
                    public void onExito(Boolean dato) {
                        Toast.makeText(Agregar_Producto.this, "Producto guardado", Toast.LENGTH_SHORT).show();
                        setResult(RESULT_OK);
                        finish(); // Inventario se refresca solo en onResume
                    }

                    @Override
                    public void onError(String mensaje) {
                        btnGuardar.setEnabled(true);
                        Toast.makeText(Agregar_Producto.this, mensaje, Toast.LENGTH_LONG).show();
                    }
                });
    }
}
