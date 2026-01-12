package com.trip.wesnap;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.canhub.cropper.CropImageView;

public class EditActivity extends AppCompatActivity {

    private CropImageView cropImageView;
    private Bitmap editedBitmap;

    public static Bitmap resBitmap;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit);

        cropImageView = findViewById(R.id.cropImageView);
        Button btnFlipH = findViewById(R.id.btn_flip_h);
        Button btnFlipV = findViewById(R.id.btn_flip_v);
        Button btnCropApply = findViewById(R.id.btn_crop_apply);
        Button btnQualityDown = findViewById(R.id.btn_quality_down);
        Button btnQualityUp = findViewById(R.id.btn_quality_up);
        Button btnSave = findViewById(R.id.btn_save_edit);

        if (resBitmap != null) {
            editedBitmap = resBitmap.copy(resBitmap.getConfig(), true);
            cropImageView.setImageBitmap(editedBitmap);
        }

        btnFlipH.setOnClickListener(v -> flipImage(true));
        btnFlipV.setOnClickListener(v -> flipImage(false));
        
        btnCropApply.setOnClickListener(v -> {
            Bitmap cropped = cropImageView.getCroppedImage();
            if (cropped != null) {
                editedBitmap = cropped;
                cropImageView.setImageBitmap(editedBitmap);
                Toast.makeText(this, "자르기 적용 완료", Toast.LENGTH_SHORT).show();
            }
        });
        
        // 화질 낮추기 (0.8배 축소)
        btnQualityDown.setOnClickListener(v -> resizeImage(0.8f));
        
        // 화질 높이기 (1.2배 확대 + 선명도 필터)
        btnQualityUp.setOnClickListener(v -> {
            resizeImage(1.2f);
            applySharpeningEffect();
        });

        btnSave.setOnClickListener(v -> {
            resBitmap = editedBitmap;
            setResult(RESULT_OK);
            finish();
        });
    }

    private void flipImage(boolean horizontal) {
        Matrix matrix = new Matrix();
        if (horizontal) matrix.postScale(-1, 1, editedBitmap.getWidth() / 2f, editedBitmap.getHeight() / 2f);
        else matrix.postScale(1, -1, editedBitmap.getWidth() / 2f, editedBitmap.getHeight() / 2f);
        
        editedBitmap = Bitmap.createBitmap(editedBitmap, 0, 0, editedBitmap.getWidth(), editedBitmap.getHeight(), matrix, true);
        cropImageView.setImageBitmap(editedBitmap);
    }

    private void resizeImage(float factor) {
        int width = (int) (editedBitmap.getWidth() * factor);
        int height = (int) (editedBitmap.getHeight() * factor);
        
        if (width > 0 && height > 0) {
            editedBitmap = Bitmap.createScaledBitmap(editedBitmap, width, height, true);
            cropImageView.setImageBitmap(editedBitmap);
            String msg = factor > 1.0f ? "화질 높이기 시도..." : "화질 낮추기 완료";
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
        }
    }

    // 시각적으로 화질이 좋아보이게 하기 위해 대비와 선명도를 조절하는 필터 적용
    private void applySharpeningEffect() {
        Bitmap base = editedBitmap.copy(Bitmap.Config.ARGB_8888, true);
        Canvas canvas = new Canvas(base);
        Paint paint = new Paint();
        
        // 대비(Contrast)를 약간 높여 선명해보이게 함
        ColorMatrix cm = new ColorMatrix(new float[] {
            1.2f, 0, 0, 0, -10,
            0, 1.2f, 0, 0, -10,
            0, 0, 1.2f, 0, -10,
            0, 0, 0, 1, 0
        });
        
        paint.setColorFilter(new ColorMatrixColorFilter(cm));
        canvas.drawBitmap(base, 0, 0, paint);
        
        editedBitmap = base;
        cropImageView.setImageBitmap(editedBitmap);
        Toast.makeText(this, "화질 높이기(대비 강화) 완료", Toast.LENGTH_SHORT).show();
    }
}