package com.example.categoriescrud;

// Import Android components
import android.app.AlertDialog;       // Dialog xác nhận xóa
import android.content.Intent;        // Chuyển màn hình
import android.os.Bundle;           // Lưu state

// Import AndroidX components
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

// Import Material components
import com.google.android.material.floatingactionbutton.FloatingActionButton;

// Import Java utils
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * MAIN ACTIVITY: Màn hình chính, hiển thị danh sách categories
 * Implements OnCategoryClickListener: Để nhận callback từ Adapter
 */
public class MainActivity extends AppCompatActivity implements CategoryAdapter.OnCategoryClickListener {
 
          // Khai báo views
          private RecyclerView recyclerView;        // List hiển thị categories
              private CategoryAdapter adapter;         // Adapter cho RecyclerView
              private FloatingActionButton fabAdd;       // Nút thêm category
             
              // Khai báo data
              private AppDatabase database;           // Room database instance
              private List<Category> categories;        // Danh sách categories

              /**
       * ONCREATE: Được gọi khi Activity được tạo lần đầu
       * Setup views, adapter, database, load dữ liệu
       * @param savedInstanceState State đã lưu (null nếu lần đầu)
       */
              @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    // Gán layout XML cho Activity
    setContentView(R.layout.activity_main);

    // Lấy database instance (Singleton)
    database = AppDatabase.getInstance(this);
    
    // Khởi tạo danh sách rỗng
    categories = new ArrayList<>();

    // Tìm views từ layout XML bằng ID
    recyclerView = findViewById(R.id.recyclerView);
    fabAdd = findViewById(R.id.fabAdd);

    // Setup RecyclerView
    // LinearLayoutManager: Hiển thị list dạng dọc
    recyclerView.setLayoutManager(new LinearLayoutManager(this));
    
    // Tạo Adapter với danh sách và listener (this = MainActivity implement interface)
    adapter = new CategoryAdapter(this, categories, this);
    
    // Gán Adapter cho RecyclerView
    recyclerView.setAdapter(adapter);

    // Xử lý click FAB (nút thêm)
    // Lambda expression: v -> { code }
    fabAdd.setOnClickListener(v -> {
      // Tạo Intent để chuyển sang AddEditCategoryActivity
      Intent intent = new Intent(MainActivity.this, AddEditCategoryActivity.class);
      // Không truyền extra → AddEditActivity hiểu là ADD mode
      startActivity(intent);
    });

    // Load danh sách categories từ database
    loadCategories();
  }

  /**
   * ONRESUME: Được gọi khi Activity hiển thị lại
   * - Lần đầu sau onCreate()
   * - Khi quay lại từ Activity khác
   * → Refresh dữ liệu để hiển thị thay đổi mới
   */
          @Override
  protected void onResume() {
    super.onResume();
    // Load lại dữ liệu (có thể đã thêm/sửa/xóa từ màn khác)
    loadCategories();
  }

  /**
   * LOAD CATEGORIES: Load danh sách từ database
   * Chạy trên background thread để không block UI
   */
          private void loadCategories() {
    // Tạo và chạy thread mới (không phải Main Thread)
    new Thread(() -> {
      // ===== BACKGROUND THREAD =====
      // Query database (có thể mất thời gian)
      List<Category> loadedCategories = database.categoryDao().getAllCategories();
      
      // ===== QUAY VỀ MAIN THREAD =====
      // runOnUiThread: Chạy code trên Main Thread (để update UI)
      runOnUiThread(() -> {
        // Xóa dữ liệu cũ
        categories.clear();
        
        // Thêm dữ liệu mới
        categories.addAll(loadedCategories);
        
        // Thông báo Adapter cập nhật UI
        adapter.updateCategories(categories);
      });
    }).start(); // Bắt đầu thread
  }

  /**
   * CALLBACK: Được gọi khi user click Edit trong Adapter
   * @param category Category cần edit
   */
          @Override
  public void onEditClick(Category category) {
    // Tạo Intent chuyển sang AddEditCategoryActivity
    Intent intent = new Intent(MainActivity.this, AddEditCategoryActivity.class);
    
    // Truyền ID của category cần edit
    // putExtra: Thêm dữ liệu vào Intent
    intent.putExtra("category_id", category.getId());
    
    // Chuyển màn hình
    startActivity(intent);
  }

  /**
   * CALLBACK: Được gọi khi user click Delete trong Adapter
   * @param category Category cần xóa
   */
          @Override
  public void onDeleteClick(Category category) {
    // Tạo AlertDialog xác nhận
    new AlertDialog.Builder(this)
        .setTitle("Delete Category")               // Tiêu đề dialog
        .setMessage("Are you sure you want to delete this category?") // Nội dung
        
        // Nút Delete
        .setPositiveButton("Delete", (dialog, which) -> {
          // User confirm xóa → Chạy thread xóa
          new Thread(() -> {
            // ===== BACKGROUND THREAD =====
            
            // Xóa file ảnh nếu có
            if (category.getImagePath() != null && !category.getImagePath().isEmpty()) {
              // Tạo File object
              File file = new File(category.getImagePath());
              
              // Kiểm tra file tồn tại
              if (file.exists()) {
                // Xóa file khỏi storage
                file.delete();
              }
            }
            
            // Xóa category khỏi database
            database.categoryDao().delete(category);
            
            // ===== QUAY VỀ MAIN THREAD =====
            runOnUiThread(() -> {
              // Refresh list để cập nhật UI
              loadCategories();
            });
          }).start();
        })
        
        // Nút Cancel
        .setNegativeButton("Cancel", null) // null = không làm gì
        
        // Hiển thị dialog
        .show();
  }
}