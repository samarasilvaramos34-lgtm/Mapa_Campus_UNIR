package com.example.mapacampusunir;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity implements OnMapReadyCallback, SensorEventListener {

    // Coordenadas centrais do Campus UNIR Porto Velho (BR-364, Porto Velho - RO)
    private static final LatLng UNIR_PORTO_VELHO = new LatLng(-8.8353, -63.9742);

    private GoogleMap mMap;
    private DatabaseHelper dbHelper;
    private Spinner spinnerFiltro;
    private FloatingActionButton fabMinhaLocalizacao;

    // Elementos da Bússola
    private ImageView imageViewBussola;
    private TextView tvDirecaoBussola;
    private TextView tvStatusSensor;
    private SensorManager sensorManager;
    private Sensor acelerometro;
    private Sensor magnetometro;

    private float[] gravidade = new float[3];
    private float[] geomagnetico = new float[3];
    private boolean temGravidade = false;
    private boolean temGeomagnetico = false;

    // Gerenciador de localização do usuário
    private LocationManager locationManager;
    private LocationListener locationListener;
    private String[] permissoes = new String[]{
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
    };

    // Mapeamento entre Marcador no Mapa e Objeto Ponto
    private Map<Marker, Ponto> markerPontoMap = new HashMap<>();

    // Executor para Geocoder assíncrono
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = new DatabaseHelper(this);

        // Validação de Permissões
        Permissoes.validarPermissoes(permissoes, this, 1);

        // Inicialização de Componentes da Interface
        spinnerFiltro = findViewById(R.id.spinnerFiltro);
       // fabMinhaLocalizacao = findViewById(R.id.fabMinhaLocalizacao);
        imageViewBussola = findViewById(R.id.imageViewBussola);
        tvDirecaoBussola = findViewById(R.id.tvDirecaoBussola);
        tvStatusSensor = findViewById(R.id.tvStatusSensor);

        configurarSpinnerFiltro();

        // Inicializar Fragmento do Mapa
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        // Configuração dos Sensores da Bússola
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            acelerometro = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            magnetometro = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);

            if (acelerometro == null || magnetometro == null) {
                tvStatusSensor.setText("Bússola indisponível no dispositivo");
                tvStatusSensor.setTextColor(0xFFFF0000); // Vermelho
            }
        }

        // Evento do botão Minha Localização
        if (fabMinhaLocalizacao != null) {
            fabMinhaLocalizacao.setOnClickListener(v -> centralizarNaLocalizacaoDoUsuario());
        }
    }

    private void configurarSpinnerFiltro() {
        String[] categorias = new String[]{"Todos", "Rampa", "Elevador", "Obstáculo"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, categorias);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFiltro.setAdapter(adapter);

        spinnerFiltro.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String categoriaSelecionada = categorias[position];
                carregarPontosNoMapa(categoriaSelecionada);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;

        // Garante que o mapa abre DIRETO centralizado no Campus UNIR Porto Velho
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(UNIR_PORTO_VELHO, 16.5f));
        mMap.getUiSettings().setZoomControlsEnabled(true);

        // Habilita a camada de ponto azul da minha localização (sem mover a câmera sozinho)
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            mMap.setMyLocationEnabled(true);
        }

        // Carrega marcadores iniciais do banco de dados no Campus UNIR
        carregarPontosNoMapa("Todos");

        // Evento de Toque no Mapa para Cadastrar Novo Ponto
        mMap.setOnMapClickListener(latLng -> exibirDialogNovoPonto(latLng));

        // Evento de Toque em Marcador para Consultar Detalhes
        mMap.setOnMarkerClickListener(marker -> {
            Ponto ponto = markerPontoMap.get(marker);
            if (ponto != null) {
                exibirDialogDetalhesPonto(ponto);
            }
            return true;
        });
    }

    private void carregarPontosNoMapa(String categoriaFiltro) {
        if (mMap == null) return;

        mMap.clear();
        markerPontoMap.clear();

        List<Ponto> pontos = dbHelper.listarPontos(categoriaFiltro);

        for (Ponto ponto : pontos) {
            LatLng posicao = new LatLng(ponto.getLatitude(), ponto.getLongitude());

            float corMarcador;
            switch (ponto.getCategoria()) {
                case "Rampa":
                    corMarcador = BitmapDescriptorFactory.HUE_GREEN;
                    break;
                case "Elevador":
                    corMarcador = BitmapDescriptorFactory.HUE_AZURE;
                    break;
                case "Obstáculo":
                    corMarcador = BitmapDescriptorFactory.HUE_RED;
                    break;
                default:
                    corMarcador = BitmapDescriptorFactory.HUE_VIOLET;
                    break;
            }

            Marker marker = mMap.addMarker(new MarkerOptions()
                    .position(posicao)
                    .title(ponto.getTitulo())
                    .snippet(ponto.getCategoria())
                    .icon(BitmapDescriptorFactory.defaultMarker(corMarcador)));

            if (marker != null) {
                markerPontoMap.put(marker, ponto);
            }
        }
    }

    private void exibirDialogNovoPonto(LatLng latLng) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Novo Registro de Acessibilidade");

        View viewDialog = LayoutInflater.from(this).inflate(R.layout.dialog_novo_ponto, null);
        TextView tvCoordenadas = viewDialog.findViewById(R.id.tvCoordenadas);
        EditText etTitulo = viewDialog.findViewById(R.id.etTitulo);
        Spinner spinnerCategoriaNovo = viewDialog.findViewById(R.id.spinnerCategoriaNovo);
        EditText etDescricao = viewDialog.findViewById(R.id.etDescricao);

        tvCoordenadas.setText(String.format(Locale.getDefault(), "Coordenadas: %.5f, %.5f", latLng.latitude, latLng.longitude));

        String[] categorias = new String[]{"Rampa", "Elevador", "Obstáculo"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, categorias);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategoriaNovo.setAdapter(adapter);

        builder.setView(viewDialog);
        builder.setPositiveButton("Salvar", (dialog, which) -> {
            String titulo = etTitulo.getText().toString().trim();
            String categoria = spinnerCategoriaNovo.getSelectedItem().toString();
            String descricao = etDescricao.getText().toString().trim();

            if (titulo.isEmpty()) {
                Toast.makeText(MainActivity.this, "Por favor, informe um título!", Toast.LENGTH_SHORT).show();
                return;
            }

            // Buscar endereço de forma assíncrona usando Geocoder
            obterEnderecoEInserirPonto(titulo, categoria, descricao, latLng);
        });

        builder.setNegativeButton("Cancelar", (dialog, which) -> dialog.dismiss());
        builder.create().show();
    }

    private void obterEnderecoEInserirPonto(String titulo, String categoria, String descricao, LatLng latLng) {
        executorService.execute(() -> {
            String enderecoResultado = "Endereço não disponível";
            try {
                Geocoder geocoder = new Geocoder(getApplicationContext(), Locale.getDefault());
                List<Address> addresses = geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1);
                if (addresses != null && !addresses.isEmpty()) {
                    Address address = addresses.get(0);
                    StringBuilder sb = new StringBuilder();
                    if (address.getThoroughfare() != null) sb.append(address.getThoroughfare()).append(", ");
                    if (address.getSubLocality() != null) sb.append(address.getSubLocality()).append(" - ");
                    if (address.getLocality() != null) sb.append(address.getLocality());
                    if (sb.length() > 0) {
                        enderecoResultado = sb.toString();
                    } else if (address.getAddressLine(0) != null) {
                        enderecoResultado = address.getAddressLine(0);
                    }
                }
            } catch (IOException e) {
                e.printStackTrace();
            }

            final String enderecoFinal = enderecoResultado;

            mainHandler.post(() -> {
                Ponto novoPonto = new Ponto(titulo, categoria, descricao, latLng.latitude, latLng.longitude, enderecoFinal);
                long idSalvo = dbHelper.salvarPonto(novoPonto);

                if (idSalvo != -1) {
                    Toast.makeText(MainActivity.this, "Ponto cadastrado com sucesso!", Toast.LENGTH_SHORT).show();
                    String filtroAtual = spinnerFiltro.getSelectedItem().toString();
                    carregarPontosNoMapa(filtroAtual);
                } else {
                    Toast.makeText(MainActivity.this, "Erro ao salvar o ponto.", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void exibirDialogDetalhesPonto(Ponto ponto) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);

        View viewDialog = LayoutInflater.from(this).inflate(R.layout.dialog_detalhes_ponto, null);
        TextView tvDetalheTitulo = viewDialog.findViewById(R.id.tvDetalheTitulo);
        TextView tvDetalheCategoria = viewDialog.findViewById(R.id.tvDetalheCategoria);
        TextView tvDetalheDescricao = viewDialog.findViewById(R.id.tvDetalheDescricao);
        TextView tvDetalheCoordenadas = viewDialog.findViewById(R.id.tvDetalheCoordenadas);
        TextView tvDetalheEndereco = viewDialog.findViewById(R.id.tvDetalheEndereco);

        tvDetalheTitulo.setText(ponto.getTitulo());
        tvDetalheCategoria.setText(ponto.getCategoria());
        tvDetalheDescricao.setText(ponto.getDescricao().isEmpty() ? "Sem descrição informada." : ponto.getDescricao());
        tvDetalheCoordenadas.setText(String.format(Locale.getDefault(), "Lat: %.5f | Lng: %.5f", ponto.getLatitude(), ponto.getLongitude()));
        tvDetalheEndereco.setText(ponto.getEndereco() != null ? ponto.getEndereco() : "Endereço não disponível");

        builder.setView(viewDialog);
        builder.setPositiveButton("Fechar", (dialog, which) -> dialog.dismiss());
        builder.create().show();
    }

    private void centralizarNaLocalizacaoDoUsuario() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, permissoes, 1);
            return;
        }

        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        if (locationManager != null) {
            Location lastKnown = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            if (lastKnown == null) {
                lastKnown = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            }

            if (lastKnown != null) {
                LatLng miPosicao = new LatLng(lastKnown.getLatitude(), lastKnown.getLongitude());
                mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(miPosicao, 17f));
            } else {
                Toast.makeText(this, "Buscando localização atual...", Toast.LENGTH_SHORT).show();
                locationListener = new LocationListener() {
                    @Override
                    public void onLocationChanged(@NonNull Location location) {
                        LatLng miPosicao = new LatLng(location.getLatitude(), location.getLongitude());
                        mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(miPosicao, 17f));
                        locationManager.removeUpdates(this);
                    }

                    @Override
                    public void onStatusChanged(String provider, int status, Bundle extras) {}
                    @Override
                    public void onProviderEnabled(@NonNull String provider) {}
                    @Override
                    public void onProviderDisabled(@NonNull String provider) {}
                };
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 1, locationListener);
            }
        }
    }

    // Lifecycle dos Sensores da Bússola
    @Override
    protected void onResume() {
        super.onResume();
        if (sensorManager != null) {
            if (acelerometro != null) {
                sensorManager.registerListener(this, acelerometro, SensorManager.SENSOR_DELAY_UI);
            }
            if (magnetometro != null) {
                sensorManager.registerListener(this, magnetometro, SensorManager.SENSOR_DELAY_UI);
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            System.arraycopy(event.values, 0, gravidade, 0, event.values.length);
            temGravidade = true;
        } else if (event.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) {
            System.arraycopy(event.values, 0, geomagnetico, 0, event.values.length);
            temGeomagnetico = true;
        }

        if (temGravidade && temGeomagnetico) {
            float[] R_mat = new float[9];
            float[] I_mat = new float[9];

            boolean sucesso = SensorManager.getRotationMatrix(R_mat, I_mat, gravidade, geomagnetico);
            if (sucesso) {
                float[] orientacao = new float[3];
                SensorManager.getOrientation(R_mat, orientacao);
                //Converte o Azimute de radianos
                float anguloAzimute = (float) Math.toDegrees(orientacao[0]);
                if (anguloAzimute < 0) {
                    anguloAzimute += 360;
                }

                // Rotaciona a imagem da rosa dos ventos
                imageViewBussola.setRotation(-anguloAzimute);

                // Determina a direção cardinal
                String direcao = obterDirecaoCardinal(anguloAzimute);

                tvDirecaoBussola.setText(String.format(Locale.getDefault(), "%.0f° · %s", anguloAzimute, direcao));
                tvStatusSensor.setText("Bússola em tempo real ativa");
                tvStatusSensor.setTextColor(0xFF008800); // Verde
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    private String obterDirecaoCardinal(float angulo) {
        if (angulo >= 337.5 || angulo < 22.5) return "Norte";
        if (angulo >= 22.5 && angulo < 67.5) return "Nordeste";
        if (angulo >= 67.5 && angulo < 112.5) return "Leste";
        if (angulo >= 112.5 && angulo < 157.5) return "Sudeste";
        if (angulo >= 157.5 && angulo < 202.5) return "Sul";
        if (angulo >= 202.5 && angulo < 247.5) return "Sudoeste";
        if (angulo >= 247.5 && angulo < 292.5) return "Oeste";
        if (angulo >= 292.5 && angulo < 337.5) return "Noroeste";
        return "Norte";
    }
}
