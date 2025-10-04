package com.example.categoriescrud;

// Import Android components
import android.Manifest;             // Constants cho permissions
import android.content.Intent;          // Chuyển màn hình, truyền data
import android.content.pm.PackageManager;     // Check permission status
import android.graphics.Bitmap;          // Đại diện cho ảnh trong memory
import android.graphics.BitmapFactory;      // Decode ảnh từ file/stream
import android.net.Uri;              // URI của ảnh từ Gallery
import android.os.Build;             // Check Android version
import android.os.Bundle;             // Lưu state
import android.provider.MediaStore;        // Constants cho Gallery
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;           // Hiển thị thông báo ngắn

// Import AndroidX components
import androidx.activity.result.ActivityResultLauncher;     // API mới cho result
import androidx.activity.result.contract.ActivityResultContracts; // Contracts có sẵn
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;    // Utilities cho Context

// Import Java I/O
import java.io.File;               // Làm việc với file
import java.io.FileOutputStream;         // Ghi file
import java.io.InputStream;            // Đọc stream

/**
 * ADD/EDIT CATEGORY ACTIVITY: Màn hình thêm hoặc sửa category
 * Mode được xác định bằng Intent extra "category_id"
 */
public class AddEditCategoryActivity extends AppCompatActivity {
 
          // Khai báo views
          private EditText etName, etDescription;    // Ô nhập tên và mô tả
              private ImageView imgPreview;         // Preview ảnh
              private Button btnSelectImage, btnSave;    // Nút chọn ảnh và lưu
             
              // Khai báo data
              private String imagePath = "";        // Đường dẫn ảnh đã lưu
              private boolean isEditMode = false;      // Flag phân biệt ADD/EDIT
              private int categoryId = -1;         // ID category (chỉ dùng khi EDIT)
              private AppDatabase database;         // Room database instance

              /**
       * ACTIVITY RESULT LAUNCHER: API mới thay thế onActivityResult
       * Launcher cho Image Picker (chọn ảnh từ Gallery)
       * registerForActivityResult: Đăng ký launcher trước khi Activity start
       */
              private ActivityResultLauncher<Intent> imagePickerLauncher = registerForActivityResult(
                  // Contract: StartActivityForResult (tương đương startActivityForResult cũ)
                  new ActivityResultContracts.StartActivityForResult(),
                 
                  // Callback: Được gọi khi Activity return result
                  result -> {
        // Kiểm tra result code = OK (user đã chọn ảnh)
        if (result.getResultCode() == RESULT_OK && result.getData() != null) {
          // Lấy URI ảnh từ Intent data
          Uri imageUri = result.getData().getData();
          
          try {
            // Mở InputStream từ URI (đọc file ảnh)
            InputStream inputStream = getContentResolver().openInputStream(imageUri);
            
            // Decode InputStream thành Bitmap (ảnh trong memory)
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
            
            // Hiển thị Bitmap lên ImageView (preview)
            imgPreview.setImageBitmap(bitmap);
            
            // Lưu Bitmap vào internal storage và lấy đường dẫn
            imagePath = saveImageToInternalStorage(bitmap);
            
            // Đóng stream
            inputStream.close();
            
          } catch (Exception e) {
            e.printStackTrace();
            // Hiển thị toast thông báo lỗi
            Toast.makeText(this, "Error loading image", Toast.LENGTH_SHORT).show();
          }
        }
      }
  );

  /**
   * PERMISSION LAUNCHER: Xin quyền đọc ảnh
   * ActivityResultContracts.RequestPermission: Contract cho xin 1 permission
   */
          private ActivityResultLauncher<String> requestPermissionLauncher = registerForActivityResult(
                  new ActivityResultContracts.RequestPermission(),
                 
                  // Callback: Nhận kết quả (granted hay denied)
                  isGranted -> {
        if (isGranted) {
          // Đã cấp quyền → Mở image picker
          openImagePicker();
        } else {
          // Từ chối quyền → Hiển thị thông báo
          Toast.makeText(this, "Permission denied", Toast.LENGTH_SHORT).show();
        }
      }
  );

  /**
   * ONCREATE: Được gọi khi Activity được tạo
   * Setup views, check mode (ADD/EDIT), load data nếu EDIT
   */
          @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    // Gán layout XML
    setContentView(R.layout.activity_add_edit_category);

    // Lấy database instance
    database = AppDatabase.getInstance(this);

    // Tìm views từ layout XML
    etName = findViewById(R.id.etName);
    etDescription = findViewById(R.id.etDescription);
    imgPreview = findViewById(R.id.imgPreview);
    btnSelectImage = findViewById(R.id.btnSelectImage);
    btnSave = findViewById(R.id.btnSave);

    // Lấy Intent đã truyền từ MainActivity
    Intent intent = getIntent();
    
    // Kiểm tra Intent có extra "category_id" không
    if (intent.hasExtra("category_id")) {
      // Có ID → EDIT mode
      isEditMode = true;
      
      // Lấy ID từ Intent
      categoryId = intent.getIntExtra("category_id", -1);
      
      // Đổi title của Activity
      setTitle("Edit Category");
      
      // Load dữ liệu category cũ để fill vào form
      loadCategoryData();
    } else {
      // Không có ID → ADD mode
      setTitle("Add Category");
    }

    // Xử lý click nút Select Image
    btnSelectImage.setOnClickListener(v -> checkPermissionAndPickImage());
    
    // Xử lý click nút Save
    btnSave.setOnClickListener(v -> saveCategory());
  }

  /**
   * CHECK PERMISSION AND PICK IMAGE: Kiểm tra quyền trước khi mở picker
   * Android 13+ (API 33+): Dùng READ_MEDIA_IMAGES
   * Android 12- (API 32-): Dùng READ_EXTERNAL_STORAGE
   */
          private void checkPermissionAndPickImage() {
    // Check Android version
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      // Android 13+ (Tiramisu = API 33)
      
      // Check permission đã granted chưa
      if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES) 
        == PackageManager.PERMISSION_GRANTED) {
        // Đã có quyền → Mở picker luôn
        openImagePicker();
      } else {
        // Chưa có quyền → Request quyền
        requestPermissionLauncher.launch(Manifest.permission.READ_MEDIA_IMAGES);
      }
    } else {
      // Android 12 trở xuống
      
      // Check permission READ_EXTERNAL_STORAGE
      if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) 
        == PackageManager.PERMISSION_GRANTED) {
        openImagePicker();
      } else {
        requestPermissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE);
      }
    }
  }

  /**
   * OPEN IMAGE PICKER: Mở Gallery để chọn ảnh
   * Dùng Intent với ACTION_PICK
   */
          private void openImagePicker() {
    // Tạo Intent mở Gallery
    Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
    
    // Launch Intent bằng launcher (sẽ nhận result trong callback)
    imagePickerLauncher.launch(intent);
  }

  /**
   * SAVE IMAGE TO INTERNAL STORAGE: Lưu Bitmap vào internal storage
   * Internal storage: /data/data/[package]/files/category_images/
   * - Không cần permission
   * - Tự động xóa khi uninstall app
   * @param bitmap Bitmap cần lưu
   * @return Đường dẫn file đã lưu (String)
   */
          private String saveImageToInternalStorage(Bitmap bitmap) {
    // Tạo thư mục "category_images" trong internal storage
    File directory = new File(getFilesDir(), "category_images");
    
    // Kiểm tra thư mục tồn tại chưa
    if (!directory.exists()) {
      // Chưa tồn tại → Tạo thư mục (mkdirs tạo cả parent directories)
      directory.mkdirs();
    }

    // Tạo tên file unique bằng timestamp (milliseconds từ epoch)
    String fileName = "IMG_" + System.currentTimeMillis() + ".jpg";
    
    // Tạo File object với đường dẫn đầy đủ
    File file = new File(directory, fileName);

    try {
      // Mở FileOutputStream để ghi file
      FileOutputStream fos = new FileOutputStream(file);
      
      // Compress Bitmap thành JPEG với quality 90% và ghi vào stream
      // CompressFormat.JPEG: Format JPEG (nhỏ hơn PNG)
      // 90: Quality 0-100 (90 = balance giữa size và quality)
      bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos);
      
      // Đóng stream (flush data và giải phóng resource)
      fos.close();
      
      // Trả về đường dẫn đầy đủ (absolute path)
      return file.getAbsolutePath();
      
    } catch (Exception e) {
      e.printStackTrace();
      // Lỗi → Trả về empty string
      return "";
    }
  }

  /**
   * LOAD CATEGORY DATA: Load dữ liệu category từ DB (chỉ dùng khi EDIT)
   * Chạy trên background thread
   */
          private void loadCategoryData() {
    // Tạo thread mới
    new Thread(() -> {
      // ===== BACKGROUND THREAD =====
      // Query database lấy category theo ID
      Category category = database.categoryDao().getCategoryById(categoryId);
      
      // ===== QUAY VỀ MAIN THREAD =====
      runOnUiThread(() -> {
        // Kiểm tra category có null không
        if (category != null) {
          // Fill dữ liệu vào form
          etName.setText(category.getName());
          etDescription.setText(category.getDescription());
          
          // Lưu imagePath cũ
          imagePath = category.getImagePath();
          
          // Load ảnh nếu có
          if (imagePath != null && !imagePath.isEmpty()) {
            File imgFile = new File(imagePath);
            
            // Check file tồn tại
            if (imgFile.exists()) {
              // Decode file thành Bitmap
              Bitmap bitmap = BitmapFactory.decodeFile(imgFile.getAbsolutePath());
              
              // Hiển thị lên ImageView
              imgPreview.setImageBitmap(bitmap);
            }
          }
        }
      });
    }).start();
  }

  /**
   * SAVE CATEGORY: Lưu (INSERT hoặc UPDATE) category vào database
   * Validate input trước, chạy trên background thread
   */
          private void saveCategory() {
    // Lấy text từ EditText và trim (xóa khoảng trắng đầu/cuối)
    String name = etName.getText().toString().trim();
    String description = etDescription.getText().toString().trim();

    // Validate: Name không được rỗng
    if (name.isEmpty()) {
      Toast.makeText(this, "Please enter category name", Toast.LENGTH_SHORT).show();
      return; // Dừng method (không save)
    }

    // Tạo thread mới để save vào DB
    new Thread(() -> {
      // ===== BACKGROUND THREAD =====
      
      if (isEditMode) {
        // ===== EDIT MODE: Update category đã có =====
        
        // Load category từ DB (lấy object đầy đủ)
        Category category = database.categoryDao().getCategoryById(categoryId);
        
        if (category != null) {
          // Set dữ liệu mới
          category.setName(name);
          category.setDescription(description);
          category.setImagePath(imagePath);
          
          // Update vào database
          database.categoryDao().update(category);
        }
        
      } else {
        // ===== ADD MODE: Insert category mới =====
        
        // Tạo Category object mới
        Category category = new Category(name, description, imagePath);
        
        // Insert vào database (trả về ID)
        database.categoryDao().insert(category);
      }

      // ===== QUAY VỀ MAIN THREAD =====
      runOnUiThread(() -> {
        // Hiển thị toast thông báo
        Toast.makeText(this,
                                  isEditMode ? "Category updated" : "Category added",
                                  Toast.LENGTH_SHORT).show();
        
        // Đóng Activity, quay lại MainActivity
        // MainActivity.onResume() sẽ được gọi → loadCategories() → UI update
        finish();
      });
    }).start();
  }
}
