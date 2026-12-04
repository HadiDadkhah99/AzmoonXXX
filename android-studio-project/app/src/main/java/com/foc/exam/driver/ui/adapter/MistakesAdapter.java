package com.foc.exam.driver.ui.adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.foc.exam.driver.databinding.ItemMistakeBinding;
import com.foc.exam.driver.model.MistakeItem;
import com.foc.exam.driver.util.PersianFormat;
import com.foc.exam.driver.util.ScrollAnimHelper;

import java.util.ArrayList;
import java.util.List;

public class MistakesAdapter extends RecyclerView.Adapter<MistakesAdapter.VH> {
    private final List<MistakeItem> items = new ArrayList<>();
    private final ScrollAnimHelper scrollAnim = new ScrollAnimHelper();

    public void submitList(List<MistakeItem> list) {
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
        ItemMistakeBinding binding = ItemMistakeBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new VH(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        holder.binding.setItem(items.get(position));
        holder.binding.setIndexLabel(PersianFormat.toFa(position + 1));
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
        final ItemMistakeBinding binding;

        VH(ItemMistakeBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
