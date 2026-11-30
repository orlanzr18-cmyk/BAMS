package com.example.bams;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ProductoAdapter extends RecyclerView.Adapter<ProductoAdapter.Fila> {

    private static final String COLOR_SELECCIONADA = "#CDE8FA"; // azul claro

    private final List<ProductoItem> productos = new ArrayList<>();
    private final Map<Integer, Integer> stock = new HashMap<>();
    private int posSeleccionada = RecyclerView.NO_POSITION;

    public void setDatos(List<ProductoItem> nuevos, Map<Integer, Integer> nuevoStock) {
        productos.clear();
        stock.clear();
        stock.putAll(nuevoStock);

        // Orden: de mayor a menor stock (empate -> por nombre)
        List<ProductoItem> ordenados = new ArrayList<>(nuevos);
        Collections.sort(ordenados, (a, b) -> {
            int cmp = Integer.compare(stockDe(b), stockDe(a));
            return cmp != 0 ? cmp : a.getNombre().compareToIgnoreCase(b.getNombre());
        });
        productos.addAll(ordenados);
        posSeleccionada = RecyclerView.NO_POSITION; // al recargar se limpia la selección
        notifyDataSetChanged();
    }

    // Stock de un producto (0 si no tiene registro en Inventario)
    private int stockDe(ProductoItem p) {
        Integer cant = stock.get(p.getId());
        return cant == null ? 0 : cant;
    }

    // Producto de la fila seleccionada (null si no hay ninguna)
    public ProductoItem getSeleccionado() {
        if (posSeleccionada == RecyclerView.NO_POSITION || posSeleccionada >= productos.size()) {
            return null;
        }
        return productos.get(posSeleccionada);
    }

    @NonNull
    @Override
    public Fila onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_producto, parent, false);
        return new Fila(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Fila h, int position) {
        ProductoItem p = productos.get(position);

        h.tvNombre.setText(p.getNombre());
        h.tvDescripcion.setText(p.getDescripcion() == null ? "-" : p.getDescripcion());
        h.tvCodigoBarra.setText(p.getCodigoBarra() == null ? "-" : p.getCodigoBarra());
        h.tvPrecio.setText(String.format(Locale.US, "L %.2f", p.getPrecio()));

        int cantidad = stockDe(p);
        h.tvStock.setText(String.valueOf(cantidad));
        // Más de 10: verde | 6 a 10: naranja | 5 o menos: rojo
        String colorStock = cantidad > 10 ? "#2E7D32" : (cantidad >= 6 ? "#EF6C00" : "#C62828");
        h.tvStock.setTextColor(Color.parseColor(colorStock));

        // Fila seleccionada en azul claro; las demás alternadas blanco / gris
        String fondo = position == posSeleccionada
                ? COLOR_SELECCIONADA
                : (position % 2 == 0 ? "#FFFFFF" : "#F5F8FC");
        h.itemView.setBackgroundColor(Color.parseColor(fondo));

        // Tocar una fila la selecciona; tocarla otra vez la deselecciona
        h.itemView.setOnClickListener(v -> {
            int pos = h.getBindingAdapterPosition();
            if (pos == RecyclerView.NO_POSITION) return;

            int anterior = posSeleccionada;
            posSeleccionada = (pos == anterior) ? RecyclerView.NO_POSITION : pos;

            if (anterior != RecyclerView.NO_POSITION) notifyItemChanged(anterior);
            if (posSeleccionada != RecyclerView.NO_POSITION) notifyItemChanged(posSeleccionada);
        });
    }

    @Override
    public int getItemCount() {
        return productos.size();
    }

    static class Fila extends RecyclerView.ViewHolder {
        TextView tvNombre, tvDescripcion, tvCodigoBarra, tvPrecio, tvStock;

        Fila(@NonNull View v) {
            super(v);
            tvNombre = v.findViewById(R.id.tvNombre);
            tvDescripcion = v.findViewById(R.id.tvDescripcion);
            tvCodigoBarra = v.findViewById(R.id.tvCodigoBarra);
            tvPrecio = v.findViewById(R.id.tvPrecio);
            tvStock = v.findViewById(R.id.tvStock);
        }
    }
}