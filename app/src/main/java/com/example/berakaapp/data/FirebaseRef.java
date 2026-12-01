package com.example.berakaapp.data;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class FirebaseRef {
    private static final String DB_URL = "https://berakaapp-3205c-default-rtdb.firebaseio.com/";

    public static DatabaseReference productos() {
        return FirebaseDatabase.getInstance(DB_URL).getReference("productos");
    }

    public static DatabaseReference movimientos() {
        return FirebaseDatabase.getInstance(DB_URL).getReference("movimientos");
    }
}
