package com.example.categoriescrud;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

// Import Glide để load ảnh
import com.bumptech.glide.Glide;

import java.io.File;
import java.util.List;

/**
 * ADAPTER: Cầu nối giữa dữ liệu và RecyclerView
 * Extends RecyclerView.Adapter<ViewHolder>
 */
public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.ViewHolder> {
 
          // Biến lưu trữ
          private Context context;       // Context để inflate layout và dùng Glide
              private List<Category> categories;  // Danh sách dữ liệu
              private OnCategoryClickListener listener; // Listener để callback khi click

              /**
       * INTERFACE: Định nghĩa callback cho click events
       * Activity implement interface này để nhận sự kiện
       */
              public interface OnCategoryClickListener {
    void onEditClick(Category category);  // Được gọi khi click Edit
                    void onDeleteClick(Category category); // Được gọi khi click Delete
                  }

  /**
   * CONSTRUCTOR: Khởi tạo Adapter
   * @param context Context của Activity
   * @param categories Danh sách categories
   * @param listener Listener để xử lý click
   */
          public CategoryAdapter(Context context, List<Category> categories, OnCategoryClickListener listener) {
    this.context = context;
    this.categories = categories;
    this.listener = listener;
  }

  /**
   * CREATE VIEWHOLDER: Tạo ViewHolder mới (inflate layout XML)
   * Được gọi khi RecyclerView cần 1 view mới (VD: lần đầu hiển thị, scroll)
   * @param parent ViewGroup cha (RecyclerView)
   * @param viewType Loại view (không dùng trong trường hợp này)
   * @return ViewHolder mới tạo
   */
          @NonNull
  @Override
  public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
    // Inflate layout XML thành View object
    View view = LayoutInflater.from(context).inflate(R.layout.item_category, parent, false);
    // Tạo ViewHolder với View vừa inflate
    return new ViewHolder(view);
  }

  /**
   * BIND VIEWHOLDER: Gán dữ liệu vào ViewHolder
   * Được gọi mỗi khi cần hiển thị dữ liệu (scroll, notifyDataSetChanged, ...)
   * @param holder ViewHolder cần bind dữ liệu
   * @param position Vị trí item trong List (0, 1, 2, ...)
   */
          @Override
  public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
    // Lấy Category tại vị trí position
    Category category = categories.get(position);
    
    // Gán tên vào TextView
    holder.tvName.setText(category.getName());
    
    // Gán mô tả vào TextView
    holder.tvDescription.setText(category.getDescription());

    // Load ảnh bằng Glide
    // Kiểm tra imagePath có null hoặc rỗng không
    if (category.getImagePath() != null && !category.getImagePath().isEmpty()) {
      // Tạo File object từ đường dẫn
      File imgFile = new File(category.getImagePath());
      
      // Kiểm tra file có tồn tại không
      if (imgFile.exists()) {
        // Dùng Glide load ảnh từ file
        Glide.with(context)                  // Khởi tạo Glide với context
            .load(imgFile)                 // Load từ File
            .placeholder(R.drawable.ic_launcher_background) // Ảnh hiển thị trong lúc load
            .into(holder.imgCategory);           // Gán vào ImageView
      }
    } else {
      // Không có ảnh → Hiển thị placeholder
      holder.imgCategory.setImageResource(R.drawable.ic_launcher_background);
    }

    // Xử lý click Edit button
    // Lambda: v -> ... là viết tắt của View.OnClickListener
    holder.imgEdit.setOnClickListener(v -> listener.onEditClick(category));
    
    // Xử lý click Delete button
    holder.imgDelete.setOnClickListener(v -> listener.onDeleteClick(category));
  }

  /**
   * GET ITEM COUNT: Trả về số lượng items
   * RecyclerView gọi method này để biết cần hiển thị bao nhiêu items
   * @return Số lượng categories
   */
          @Override
  public int getItemCount() {
    return categories.size();
  }

  /**
   * UPDATE CATEGORIES: Cập nhật danh sách và refresh UI
   * Gọi method này khi dữ liệu thay đổi (thêm, sửa, xóa)
   * @param newCategories Danh sách mới
   */
          public void updateCategories(List<Category> newCategories) {
    this.categories = newCategories;
    // Thông báo RecyclerView cập nhật toàn bộ (re-render)
    notifyDataSetChanged();
  }

  /**
   * VIEWHOLDER: Giữ reference các view trong 1 item
   * Tránh gọi findViewById nhiều lần (tăng performance)
   * static: Không cần truy cập outer class
   */
          static class ViewHolder extends RecyclerView.ViewHolder {
    // Khai báo các view
            ImageView imgCategory, imgEdit, imgDelete;
    TextView tvName, tvDescription;

    /**
     * CONSTRUCTOR: Tìm và lưu reference các view
     * Chỉ gọi 1 lần khi tạo ViewHolder
     * @param itemView View của 1 item (từ onCreateViewHolder)
     */
            public ViewHolder(@NonNull View itemView) {
      super(itemView);
      // Tìm và lưu reference các view bằng findViewById
      imgCategory = itemView.findViewById(R.id.imgCategory);
      tvName = itemView.findViewById(R.id.tvName);
      tvDescription = itemView.findViewById(R.id.tvDescription);
      imgEdit = itemView.findViewById(R.id.imgEdit);
      imgDelete = itemView.findViewById(R.id.imgDelete);
    }
  }
}
