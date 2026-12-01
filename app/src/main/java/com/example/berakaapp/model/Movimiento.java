package com.example.berakaapp.model;

public class Movimiento {
    private String id;
    private String productoId;
    private String productoNombre;
    private String tipo; // "ENTRADA" o "SALIDA"
    private int cantidad;
    private String nota;
    private long fechaMillis;

    public Movimiento() {}

    public Movimiento(String id, String productoId, String productoNombre, String tipo, int cantidad, String nota, long fechaMillis) {
        this.id = id;
        this.productoId = productoId;
        this.productoNombre = productoNombre;
        this.tipo = tipo;
        this.cantidad = cantidad;
        this.nota = nota;
        this.fechaMillis = fechaMillis;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getProductoId() { return productoId; }
    public void setProductoId(String productoId) { this.productoId = productoId; }

    public String getProductoNombre() { return productoNombre; }
    public void setProductoNombre(String productoNombre) { this.productoNombre = productoNombre; }

    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }

    public int getCantidad() { return cantidad; }
    public void setCantidad(int cantidad) { this.cantidad = cantidad; }

    public String getNota() { return nota; }
    public void setNota(String nota) { this.nota = nota; }

    public long getFechaMillis() { return fechaMillis; }
    public void setFechaMillis(long fechaMillis) { this.fechaMillis = fechaMillis; }
}
