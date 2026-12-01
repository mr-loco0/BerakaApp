package com.example.berakaapp;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.berakaapp.data.FirebaseRef;
import com.example.berakaapp.model.Producto;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ReportesActivity extends AppCompatActivity {

    private TextView tvResumen, tvTituloLista;
    private EditText etBuscar;
    private ListView lvReporteProductos;

    private final List<Producto> todosLosProductos = new ArrayList<>();
    private final List<String> lineasMostradas = new ArrayList<>();
    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reportes);

        tvResumen = findViewById(R.id.tvResumen);
        tvTituloLista = findViewById(R.id.tvTituloLista);
        etBuscar = findViewById(R.id.etBuscar);
        lvReporteProductos = findViewById(R.id.lvReporteProductos);

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, lineasMostradas);
        lvReporteProductos.setAdapter(adapter);

        etBuscar.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                actualizarVista(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        escucharProductos();
    }

    private void escucharProductos() {
        FirebaseRef.productos().addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                todosLosProductos.clear();
                for (DataSnapshot item : snapshot.getChildren()) {
                    Producto p = item.getValue(Producto.class);
                    if (p != null) {
                        if (p.getId() == null) p.setId(item.getKey());
                        todosLosProductos.add(p);
                    }
                }
                actualizarVista(etBuscar.getText().toString());
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(ReportesActivity.this, "Error en reportes: " + error.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void actualizarVista(String filtro) {
        int totalProductos = todosLosProductos.size();
        int totalUnidades = 0;
        int stockBajoCount = 0;
        double valorTotal = 0.0;

        for (Producto p : todosLosProductos) {
            totalUnidades += p.getStock();
            valorTotal += (p.getPrecio() * p.getStock());
            if (p.getStock() <= p.getStockMinimo()) {
                stockBajoCount++;
            }
        }

        tvResumen.setText(String.format(Locale.getDefault(),
                "Productos: %d | Unidades en stock: %d\nValor estimado: Q%.2f | Stock bajo: %d",
                totalProductos, totalUnidades, valorTotal, stockBajoCount));

        String consulta = filtro == null ? "" : filtro.trim().toLowerCase(Locale.getDefault());
        lineasMostradas.clear();

        for (Producto p : todosLosProductos) {
            String nombre = p.getNombre() != null ? p.getNombre().toLowerCase(Locale.getDefault()) : "";
            String categoria = p.getCategoria() != null ? p.getCategoria().toLowerCase(Locale.getDefault()) : "";

            if (consulta.isEmpty() || nombre.contains(consulta) || categoria.contains(consulta)) {
                boolean bajo = p.getStock() <= p.getStockMinimo();
                String estado = bajo ? "STOCK BAJO (mín: " + p.getStockMinimo() + ")" : "OK";
                String detalle = String.format(Locale.getDefault(),
                        "%s — %s | Stock: %d | Q%.2f | %s",
                        p.getNombre(), p.getCategoria(), p.getStock(), p.getPrecio(), estado);
                lineasMostradas.add(detalle);
            }
        }

        tvTituloLista.setText(consulta.isEmpty()
                ? "Todos los productos (" + lineasMostradas.size() + "):"
                : "Resultados para \"" + filtro.trim() + "\" (" + lineasMostradas.size() + "):");

        adapter.notifyDataSetChanged();
    }
}
