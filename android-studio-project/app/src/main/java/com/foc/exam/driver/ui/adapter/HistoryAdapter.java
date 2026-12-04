package com.foc.exam.driver.ui.adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.foc.exam.driver.databinding.ItemHistoryBinding;
import com.foc.exam.driver.model.ExamHistoryItem;
import com.foc.exam.driver.util.ScrollAnimHelper;

import java.util.ArrayList;
import java.util.List;

public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.VH> {
    private final List<ExamHistoryItem> items = new ArrayList<>();
    private final ScrollAnimHelper scrollAnim = new ScrollAnimHelper();

    public void submitList(List<ExamHistoryItem> list) {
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
        ItemHistoryBinding binding = ItemHistoryBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new VH(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        holder.binding.setItem(items.get(position));
        holder.binding.executePendingBindings();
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
        final ItemHistoryBinding binding;

        VH(ItemHistoryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
