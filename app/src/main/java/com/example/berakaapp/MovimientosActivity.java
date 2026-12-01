package com.example.berakaapp;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.berakaapp.data.FirebaseRef;
import com.example.berakaapp.model.Movimiento;
import com.example.berakaapp.model.Producto;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MovimientosActivity extends AppCompatActivity {

    private Spinner spProductos;
    private RadioButton rbEntrada, rbSalida;
    private EditText etCantidad, etNota;
    private Button btnRegistrarMovimiento;
    private ListView lvMovimientos;

    private final List<Producto> productosList = new ArrayList<>();
    private final List<String> productosNombres = new ArrayList<>();
    private ArrayAdapter<String> spinnerAdapter;

    private final List<String> movimientosTextos = new ArrayList<>();
    private ArrayAdapter<String> movimientosAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_movimientos);

        spProductos = findViewById(R.id.spProductos);
        rbEntrada = findViewById(R.id.rbEntrada);
        rbSalida = findViewById(R.id.rbSalida);
        etCantidad = findViewById(R.id.etCantidad);
        etNota = findViewById(R.id.etNota);
        btnRegistrarMovimiento = findViewById(R.id.btnRegistrarMovimiento);
        lvMovimientos = findViewById(R.id.lvMovimientos);

        spinnerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, productosNombres);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spProductos.setAdapter(spinnerAdapter);

        movimientosAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, movimientosTextos);
        lvMovimientos.setAdapter(movimientosAdapter);

        btnRegistrarMovimiento.setOnClickListener(v -> registrarMovimiento());

        cargarProductosEnSpinner();
        escucharMovimientos();
    }

    private void cargarProductosEnSpinner() {
        FirebaseRef.productos().addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                productosList.clear();
                productosNombres.clear();

                for (DataSnapshot item : snapshot.getChildren()) {
                    Producto p = item.getValue(Producto.class);
                    if (p != null) {
                        if (p.getId() == null) p.setId(item.getKey());
                        productosList.add(p);
                        productosNombres.add(p.getNombre() + " (Stock: " + p.getStock() + ")");
                    }
                }
                spinnerAdapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(MovimientosActivity.this, "Error cargando productos: " + error.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void registrarMovimiento() {
        int pos = spProductos.getSelectedItemPosition();
        if (pos < 0 || pos >= productosList.size()) {
            Toast.makeText(this, "Primero crea o selecciona un producto", Toast.LENGTH_SHORT).show();
            return;
        }

        String cantStr = etCantidad.getText().toString().trim();
        String nota = etNota.getText().toString().trim();

        if (TextUtils.isEmpty(cantStr)) {
            Toast.makeText(this, "Ingresa una cantidad", Toast.LENGTH_SHORT).show();
            return;
        }

        int cantidad;
        try {
            cantidad = Integer.parseInt(cantStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Cantidad inválida", Toast.LENGTH_SHORT).show();
            return;
        }

        if (cantidad <= 0) {
            Toast.makeText(this, "La cantidad debe ser mayor a 0", Toast.LENGTH_SHORT).show();
            return;
        }

        Producto seleccionado = productosList.get(pos);
        String tipo = rbEntrada.isChecked() ? "ENTRADA" : "SALIDA";
        int nuevoStock = rbEntrada.isChecked()
                ? seleccionado.getStock() + cantidad
                : seleccionado.getStock() - cantidad;

        if (nuevoStock < 0) {
            Toast.makeText(this, "No hay suficiente stock para esa salida (Stock actual: " + seleccionado.getStock() + ")", Toast.LENGTH_LONG).show();
            return;
        }

        String movId = FirebaseRef.movimientos().push().getKey();
        if (movId == null) return;

        long ahora = System.currentTimeMillis();
        String notaFinal = TextUtils.isEmpty(nota) ? (tipo + " de inventario") : nota;
        Movimiento mov = new Movimiento(movId, seleccionado.getId(), seleccionado.getNombre(), tipo, cantidad, notaFinal, ahora);

        // 1. Guardar movimiento
        FirebaseRef.movimientos().child(movId).setValue(mov);
        // 2. Actualizar stock del producto
        FirebaseRef.productos().child(seleccionado.getId()).child("stock").setValue(nuevoStock)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "Movimiento registrado. Nuevo stock: " + nuevoStock, Toast.LENGTH_SHORT).show();
                    etCantidad.setText("");
                    etNota.setText("");
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error actualizando stock: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void escucharMovimientos() {
        FirebaseRef.movimientos().addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<String> temp = new ArrayList<>();
                SimpleDateFormat sdf = new SimpleDateFormat("dd/MM HH:mm", Locale.getDefault());

                for (DataSnapshot item : snapshot.getChildren()) {
                    Movimiento m = item.getValue(Movimiento.class);
                    if (m != null) {
                        String signo = "ENTRADA".equals(m.getTipo()) ? "+" : "-";
                        String fecha = sdf.format(new Date(m.getFechaMillis()));
                        String linea = String.format(Locale.getDefault(),
                                "[%s] %s %s%d — %s (%s)",
                                fecha, m.getProductoNombre(), signo, m.getCantidad(), m.getTipo(), m.getNota());
                        temp.add(linea);
                    }
                }
                Collections.reverse(temp);
                movimientosTextos.clear();
                movimientosTextos.addAll(temp);
                movimientosAdapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(MovimientosActivity.this, "Error leyendo movimientos: " + error.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }
}
