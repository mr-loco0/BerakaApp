package com.example.berakaapp;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.berakaapp.data.FirebaseRef;
import com.example.berakaapp.model.Producto;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private EditText etNombre, etCategoria, etPrecio, etStock, etStockMinimo;
    private Button btnGuardar, btnLimpiar, btnIrDetalle, btnIrReporte;
    private ListView lvProductos;

    private final List<Producto> listaProductos = new ArrayList<>();
    private final List<String> listaTextos = new ArrayList<>();
    private ArrayAdapter<String> adapter;

    private Producto productoSeleccionado = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etNombre = findViewById(R.id.etNombre);
        etCategoria = findViewById(R.id.etCategoria);
        etPrecio = findViewById(R.id.etPrecio);
        etStock = findViewById(R.id.etStock);
        etStockMinimo = findViewById(R.id.etStockMinimo);

        btnGuardar = findViewById(R.id.btnGuardar);
        btnLimpiar = findViewById(R.id.btnLimpiar);
        btnIrDetalle = findViewById(R.id.btnIrDetalle);
        btnIrReporte = findViewById(R.id.btnIrReporte);
        lvProductos = findViewById(R.id.lvProductos);

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, listaTextos);
        lvProductos.setAdapter(adapter);

        btnGuardar.setOnClickListener(v -> guardarOActualizarProducto());
        btnLimpiar.setOnClickListener(v -> limpiarFormulario());

        // Tocar un producto: lo carga para editar o permite eliminarlo
        lvProductos.setOnItemClickListener((parent, view, position, id) -> {
            Producto p = listaProductos.get(position);
            mostrarOpcionesProducto(p);
        });

        // Navegación a las siguientes pantallas (las creamos enseguida)
        btnIrDetalle.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, MovimientosActivity.class)));

        btnIrReporte.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, ReportesActivity.class)));
        escucharProductos();
    }

    private void guardarOActualizarProducto() {
        String nombre = etNombre.getText().toString().trim();
        String categoria = etCategoria.getText().toString().trim();
        String precioStr = etPrecio.getText().toString().trim();
        String stockStr = etStock.getText().toString().trim();
        String stockMinStr = etStockMinimo.getText().toString().trim();

        if (TextUtils.isEmpty(nombre) || TextUtils.isEmpty(categoria)
                || TextUtils.isEmpty(precioStr) || TextUtils.isEmpty(stockStr)) {
            Toast.makeText(this, "Completa nombre, categoría, precio y stock", Toast.LENGTH_SHORT).show();
            return;
        }

        double precio;
        int stock;
        int stockMinimo;

        try {
            precio = Double.parseDouble(precioStr);
            stock = Integer.parseInt(stockStr);
            stockMinimo = TextUtils.isEmpty(stockMinStr) ? 3 : Integer.parseInt(stockMinStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Revisa que precio y cantidades sean números válidos", Toast.LENGTH_SHORT).show();
            return;
        }

        if (productoSeleccionado == null) {
            String nuevoId = FirebaseRef.productos().push().getKey();
            if (nuevoId == null) {
                Toast.makeText(this, "No se pudo generar ID en Firebase", Toast.LENGTH_SHORT).show();
                return;
            }
            Producto nuevo = new Producto(nuevoId, nombre, categoria, precio, stock, stockMinimo);
            FirebaseRef.productos().child(nuevoId).setValue(nuevo)
                    .addOnSuccessListener(unused -> {
                        Toast.makeText(this, "Producto guardado", Toast.LENGTH_SHORT).show();
                        limpiarFormulario();
                    })
                    .addOnFailureListener(e ->
                            Toast.makeText(this, "Error al guardar: " + e.getMessage(), Toast.LENGTH_LONG).show());
        } else {
            String idExistente = productoSeleccionado.getId();
            Producto actualizado = new Producto(idExistente, nombre, categoria, precio, stock, stockMinimo);
            FirebaseRef.productos().child(idExistente).setValue(actualizado)
                    .addOnSuccessListener(unused -> {
                        Toast.makeText(this, "Producto actualizado", Toast.LENGTH_SHORT).show();
                        limpiarFormulario();
                    })
                    .addOnFailureListener(e ->
                            Toast.makeText(this, "Error al actualizar: " + e.getMessage(), Toast.LENGTH_LONG).show());
        }
    }

    private void mostrarOpcionesProducto(Producto p) {
        String[] opciones = {"Editar en formulario", "Eliminar producto"};
        new AlertDialog.Builder(this)
                .setTitle(p.getNombre())
                .setItems(opciones, (dialog, which) -> {
                    if (which == 0) {
                        cargarEnFormulario(p);
                    } else if (which == 1) {
                        eliminarProducto(p);
                    }
                })
                .show();
    }

    private void cargarEnFormulario(Producto p) {
        productoSeleccionado = p;
        etNombre.setText(p.getNombre());
        etCategoria.setText(p.getCategoria());
        etPrecio.setText(String.valueOf(p.getPrecio()));
        etStock.setText(String.valueOf(p.getStock()));
        etStockMinimo.setText(String.valueOf(p.getStockMinimo()));
        btnGuardar.setText("Actualizar");
    }

    private void eliminarProducto(Producto p) {
        if (p.getId() == null) return;
        FirebaseRef.productos().child(p.getId()).removeValue()
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "Producto eliminado", Toast.LENGTH_SHORT).show();
                    if (productoSeleccionado != null && p.getId().equals(productoSeleccionado.getId())) {
                        limpiarFormulario();
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error al eliminar: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void limpiarFormulario() {
        productoSeleccionado = null;
        etNombre.setText("");
        etCategoria.setText("");
        etPrecio.setText("");
        etStock.setText("");
        etStockMinimo.setText("");
        btnGuardar.setText("Guardar");
        etNombre.requestFocus();
    }

    private void escucharProductos() {
        FirebaseRef.productos().addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                listaProductos.clear();
                listaTextos.clear();

                for (DataSnapshot item : snapshot.getChildren()) {
                    Producto p = item.getValue(Producto.class);
                    if (p != null) {
                        if (p.getId() == null) {
                            p.setId(item.getKey());
                        }
                        listaProductos.add(p);
                        String alerta = p.getStock() <= p.getStockMinimo() ? " [BAJO]" : "";
                        String texto = String.format(Locale.getDefault(),
                                "%s (%s) — Q%.2f | Stock: %d%s",
                                p.getNombre(), p.getCategoria(), p.getPrecio(), p.getStock(), alerta);
                        listaTextos.add(texto);
                    }
                }
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(MainActivity.this, "Error de lectura: " + error.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }
}