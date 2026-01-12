package com.trip.wesnap;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class HomeActivity extends AppCompatActivity {

    private ImageView ivCaptured;
    private TextView tvPlaceholder;
    private Button btnSend;
    private Bitmap capturedBitmap;
    private Uri photoUri;
    private File photoFile;

    private final ActivityResultLauncher<Intent> takePictureLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK) {
                    capturedBitmap = BitmapFactory.decodeFile(photoFile.getAbsolutePath());
                    updateUIWithImage();
                }
            }
    );

    private final ActivityResultLauncher<Intent> editPictureLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK) {
                    capturedBitmap = EditActivity.resBitmap;
                    updateUIWithImage();
                }
            }
    );

    private final ActivityResultLauncher<String> requestPermissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            isGranted -> {
                if (isGranted) openCamera();
                else Toast.makeText(this, "카메라 권한이 필요합니다.", Toast.LENGTH_SHORT).show();
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.home);

        ivCaptured = findViewById(R.id.iv_captured);
        tvPlaceholder = findViewById(R.id.tv_placeholder);
        btnSend = findViewById(R.id.btn_send);
        Button btnCamera = findViewById(R.id.btn_camera);

        btnCamera.setOnClickListener(v -> checkCameraPermission());

        ivCaptured.setOnClickListener(v -> {
            if (capturedBitmap != null) {
                EditActivity.resBitmap = capturedBitmap;
                Intent intent = new Intent(HomeActivity.this, EditActivity.class);
                editPictureLauncher.launch(intent);
            }
        });

        btnSend.setOnClickListener(v -> {
            if (capturedBitmap != null) uploadImage(capturedBitmap);
        });
    }

    private void updateUIWithImage() {
        ivCaptured.setImageBitmap(capturedBitmap);
        tvPlaceholder.setVisibility(View.GONE);
        btnSend.setEnabled(true);
    }

    private void checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            openCamera();
        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void openCamera() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        try {
            photoFile = new File(getExternalCacheDir(), "temp_photo.jpg");
            photoUri = FileProvider.getUriForFile(this, "com.trip.wesnap.fileprovider", photoFile);
            takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoUri);
            takePictureLauncher.launch(takePictureIntent);
        } catch (Exception e) {
            Toast.makeText(this, "카메라를 실행할 수 없습니다.", Toast.LENGTH_SHORT).show();
        }
    }

    private void uploadImage(Bitmap bitmap) {
        File file = bitmapToFile(bitmap);
        if (file == null) return;

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl("https://your-api-server.com/")
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        ApiService apiService = retrofit.create(ApiService.class);
        RequestBody requestFile = RequestBody.create(file, MediaType.parse("image/jpeg"));
        MultipartBody.Part body = MultipartBody.Part.createFormData("image", file.getName(), requestFile);

        apiService.uploadImage(body).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                if (response.isSuccessful()) Toast.makeText(HomeActivity.this, "전송 성공!", Toast.LENGTH_SHORT).show();
                else Toast.makeText(HomeActivity.this, "전송 실패: " + response.code(), Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                Toast.makeText(HomeActivity.this, "네트워크 오류: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private File bitmapToFile(Bitmap bitmap) {
        File file = new File(getCacheDir(), "captured_image.jpg");
        try (FileOutputStream fos = new FileOutputStream(file)) {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos);
            fos.flush();
            return file;
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }
}