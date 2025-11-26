package com.example.conversordemonedasimple;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.WindowInsetsControllerCompat;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;

public class MainActivity extends AppCompatActivity {

    EditText editMonto;
    Spinner spOrigen, spDestino;
    Button btnConvertir;
    TextView textResultado;

    // Aquí almacenamos las tasas descargadas
    private final HashMap<String, Double> tasas = new HashMap<>();

    // Monedas disponibles
    private final String[] MONEDAS = {"USD", "MXN", "EUR", "JPY", "CAD"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Obtener el controlador de la ventana
        WindowInsetsControllerCompat insetsController =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());

            // true: Hace los iconos negros para fondos claros
            // false: Mantiene los iconosblancos (para fondos oscuros)
            insetsController.setAppearanceLightStatusBars(true);

        /*// Obtenerla vista raíz (root view) del layout
        View rootView = findViewById(R.id.main);

        // Aplicar el listener para manejar los insets de la ventana
        ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, insets) -> {

            // Obtener el tipo de insets que representan las barras del sistema (barra de estados y navegación)
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());

            // Aplicar el relleno (padding) a la vista raíz
            // El padding se aplica solo en los bordes que lo necesitan
            v.setPadding(
                    systemBars.left,
                    systemBars.top,
                    systemBars.right,
                    systemBars.bottom
            );

            return insets;
        });*/

        editMonto = findViewById(R.id.editTextMonto);
        spOrigen = findViewById(R.id.spinnerOrigen);
        spDestino = findViewById(R.id.spinnerDestino);
        textResultado = findViewById(R.id.textViewResultado);
        btnConvertir = findViewById(R.id.buttonConvertir);

        // Configurar los spinners
        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, MONEDAS);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);

        spOrigen.setAdapter(adapter);
        spDestino.setAdapter(adapter);

        // Descargar las tasas al iniciar
        obtenerTasasDesdeInternet();

        btnConvertir.setOnClickListener(v -> convertir());
    }

    private void obtenerTasasDesdeInternet() {
        new Thread(() -> {
            try {
                URL url = new URL("https://api.frankfurter.dev/v1/latest?to=EUR&to=USD,MXN,JPY,CAD");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");

                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(conn.getInputStream()));

                StringBuilder result = new StringBuilder();
                String line;

                while ((line = reader.readLine()) != null) {
                    result.append(line);
                }

                reader.close();
                conn.disconnect();

                JSONObject json = new JSONObject(result.toString());
                JSONObject rates = json.getJSONObject("rates");

                // Guarda todas las tasas
                tasas.put("EUR", 1.0);  // BASE
                tasas.put("USD", rates.getDouble("USD"));
                tasas.put("MXN", rates.getDouble("MXN"));
                tasas.put("JPY", rates.getDouble("JPY"));
                tasas.put("CAD", rates.getDouble("CAD"));

                runOnUiThread(() ->
                    Toast.makeText(this, "Tasas actualizadas", Toast.LENGTH_SHORT).show()
                );

            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() ->
                    Toast.makeText(this, "Error descargando tasas", Toast.LENGTH_SHORT).show()
                );
            }
        }).start();
    }

    private void convertir() {
        String montoStr = editMonto.getText().toString().trim();

        if (montoStr.isEmpty()) {
            Toast.makeText(this, "Ingrese un monto", Toast.LENGTH_SHORT).show();
            return;
        }

        if (tasas.isEmpty()) {
            Toast.makeText(this, "Tasas no descargadas", Toast.LENGTH_SHORT).show();
        }

        double monto = Double.parseDouble(montoStr);
        String origen = spOrigen.getSelectedItem().toString();
        String destino = spDestino.getSelectedItem().toString();

        double tasaOrigen = tasas.get(origen);
        double tasaDestino = tasas.get(destino);

        // Base UER → (monto / tasaOrigen) * tasaDestino
        double resultado = (monto / tasaOrigen) * tasaDestino;

        textResultado.setText(String.format("Resultado: %.2f", resultado, destino));
    }
}