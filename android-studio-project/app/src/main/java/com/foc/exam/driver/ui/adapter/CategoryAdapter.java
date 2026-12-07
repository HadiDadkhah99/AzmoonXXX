package com.foc.exam.driver.ui.adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.foc.exam.driver.databinding.ItemCategoryBinding;
import com.foc.exam.driver.model.CategoryItem;
import com.foc.exam.driver.util.ScrollAnimHelper;

import java.util.ArrayList;
import java.util.List;

public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.VH> {
    public interface OnCategoryActionListener {
        void onQuickTest(CategoryItem item);
        void onDriveTest(CategoryItem item);
    }

    private final List<CategoryItem> items = new ArrayList<>();
    private final OnCategoryActionListener listener;
    private final ScrollAnimHelper scrollAnim = new ScrollAnimHelper();

    public CategoryAdapter(OnCategoryActionListener listener) {
        this.listener = listener;
    }

    public void submitList(List<CategoryItem> list) {
        items.clear();
        if (list != null) {
            items.addAll(list);
        }
        scrollAnim.reset();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemCategoryBinding binding = ItemCategoryBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new VH(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        CategoryItem item = items.get(position);
        holder.binding.setItem(item);
        holder.binding.executePendingBindings();
        if (item.getIconResId() != 0) {
            holder.binding.ivCategoryIcon.setImageResource(item.getIconResId());
        }
        holder.binding.btnQuickTest.setOnClickListener(v -> {
            if (listener != null) listener.onQuickTest(item);
        });
        holder.binding.btnDriveTest.setOnClickListener(v -> {
            if (listener != null) listener.onDriveTest(item);
        });
        scrollAnim.animateOnBind(holder.itemView, position);
    }

    @Override
    public void onViewDetachedFromWindow(@NonNull VH holder) {
        super.onViewDetachedFromWindow(holder);
        scrollAnim.clear(holder.itemView);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ItemCategoryBinding binding;

        VH(ItemCategoryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
