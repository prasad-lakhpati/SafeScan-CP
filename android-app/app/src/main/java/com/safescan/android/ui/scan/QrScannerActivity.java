package com.safescan.android.ui.scan;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.OptIn;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ExperimentalGetImage;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.barcode.BarcodeScanner;
import com.google.mlkit.vision.barcode.BarcodeScannerOptions;
import com.google.mlkit.vision.barcode.BarcodeScanning;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.common.InputImage;
import com.safescan.android.R;
import com.safescan.android.data.repository.Resource;
import com.safescan.android.data.repository.SafeScanRepository;
import com.safescan.android.ui.search.ManualSearchActivity;
import com.safescan.android.util.UpiQrParser;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

public class QrScannerActivity extends AppCompatActivity {

    private PreviewView previewView;
    private ProgressBar progressBar;
    private TextView tvScanStatus;
    private SafeScanRepository repository;
    private ExecutorService cameraExecutor;
    private BarcodeScanner barcodeScanner;
    private final AtomicBoolean processingScan = new AtomicBoolean(false);
    private String lastHandledPayload = null;

    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    startCamera();
                } else {
                    tvScanStatus.setText("Camera permission denied. Use Manual UPI Search below.");
                    Toast.makeText(this, "Camera permission is required to scan QR codes", Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_qr_scanner);

        previewView = findViewById(R.id.previewView);
        progressBar = findViewById(R.id.progressBar);
        tvScanStatus = findViewById(R.id.tvScanStatus);
        repository = new SafeScanRepository(this);
        cameraExecutor = Executors.newSingleThreadExecutor();

        BarcodeScannerOptions options = new BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build();
        barcodeScanner = BarcodeScanning.getClient(options);

        findViewById(R.id.btnClose).setOnClickListener(v -> finish());
        findViewById(R.id.btnManualFallback).setOnClickListener(v -> {
            startActivity(new Intent(this, ManualSearchActivity.class));
            finish();
        });

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);
        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();
                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                ImageAnalysis analysis = new ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();
                analysis.setAnalyzer(cameraExecutor, this::analyzeImage);

                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis);
            } catch (Exception e) {
                tvScanStatus.setText("Camera error: " + e.getMessage());
            }
        }, ContextCompat.getMainExecutor(this));
    }

    @OptIn(markerClass = ExperimentalGetImage.class)
    private void analyzeImage(ImageProxy imageProxy) {
        if (processingScan.get() || imageProxy.getImage() == null) {
            imageProxy.close();
            return;
        }
        InputImage image = InputImage.fromMediaImage(
                imageProxy.getImage(), imageProxy.getImageInfo().getRotationDegrees());

        barcodeScanner.process(image)
                .addOnSuccessListener(barcodes -> {
                    for (Barcode barcode : barcodes) {
                        String raw = barcode.getRawValue();
                        if (raw != null && !raw.isEmpty() && !raw.equals(lastHandledPayload)) {
                            handleDetectedQr(raw);
                            break;
                        }
                    }
                })
                .addOnCompleteListener(task -> imageProxy.close());
    }

    private void handleDetectedQr(String rawPayload) {
        if (!processingScan.compareAndSet(false, true)) return;
        lastHandledPayload = rawPayload;

        UpiQrParser.ParsedQrResult parsed = UpiQrParser.parse(rawPayload);
        if (!parsed.valid) {
            runOnUiThread(() -> {
                tvScanStatus.setText(parsed.errorMessage);
                Toast.makeText(this, parsed.errorMessage, Toast.LENGTH_SHORT).show();
                processingScan.set(false);
            });
            return;
        }

        runOnUiThread(() -> {
            progressBar.setVisibility(View.VISIBLE);
            tvScanStatus.setText("Validating receiver with SafeScan backend...");
            repository.scanQr(rawPayload, "CAMERA_QR").observe(this, res -> {
                if (res.status == Resource.Status.SUCCESS && res.data != null) {
                    progressBar.setVisibility(View.GONE);
                    Intent intent = new Intent(this, PaymentDetailsActivity.class);
                    intent.putExtra(PaymentDetailsActivity.EXTRA_PAYMENT_DETAILS, res.data);
                    startActivity(intent);
                    finish();
                } else if (res.status == Resource.Status.ERROR) {
                    progressBar.setVisibility(View.GONE);
                    tvScanStatus.setText(res.message);
                    Toast.makeText(this, res.message, Toast.LENGTH_LONG).show();
                    processingScan.set(false);
                }
            });
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cameraExecutor != null) cameraExecutor.shutdown();
        if (barcodeScanner != null) barcodeScanner.close();
    }
}
