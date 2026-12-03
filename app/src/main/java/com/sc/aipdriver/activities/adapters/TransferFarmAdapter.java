package com.sc.aipdriver.activities.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.sc.aipdriver.R;
import com.sc.aipdriver.activities.models.UndeliveredFarmItem;

import java.util.ArrayList;
import java.util.List;

public class TransferFarmAdapter extends RecyclerView.Adapter<TransferFarmAdapter.ViewHolder> {

    private List<UndeliveredFarmItem> farmList;
    private OnSelectionChangeListener listener;

    public interface OnSelectionChangeListener {
        void onSelectionChanged();
    }

    public TransferFarmAdapter(List<UndeliveredFarmItem> farmList, OnSelectionChangeListener listener) {
        this.farmList = farmList != null ? farmList : new ArrayList<>();
        this.listener = listener;
    }

    public void updateData(List<UndeliveredFarmItem> newFarmList) {
        this.farmList = newFarmList != null ? newFarmList : new ArrayList<>();
        notifyDataSetChanged();
    }

    public void selectAll(boolean selectAll) {
        for (UndeliveredFarmItem item : farmList) {
            item.setSelected(selectAll);
        }
        notifyDataSetChanged();
        if (listener != null) {
            listener.onSelectionChanged();
        }
    }

    public boolean isAllSelected() {
        if (farmList.isEmpty()) return false;
        for (UndeliveredFarmItem item : farmList) {
            if (!item.isSelected()) return false;
        }
        return true;
    }

    public List<UndeliveredFarmItem> getSelectedFarms() {
        List<UndeliveredFarmItem> selectedList = new ArrayList<>();
        for (UndeliveredFarmItem item : farmList) {
            if (item.isSelected()) {
                selectedList.add(item);
            }
        }
        return selectedList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_transfer_farm, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        UndeliveredFarmItem farmItem = farmList.get(position);
        holder.tvFarmName.setText(farmItem.getFarmName() != null ? farmItem.getFarmName().toUpperCase() : "");
        holder.cbFarmSelect.setChecked(farmItem.isSelected());

        View.OnClickListener clickListener = v -> {
            boolean newState = !farmItem.isSelected();
            farmItem.setSelected(newState);
            holder.cbFarmSelect.setChecked(newState);
            if (listener != null) {
                listener.onSelectionChanged();
            }
        };

        holder.itemView.setOnClickListener(clickListener);
        holder.cbFarmSelect.setOnClickListener(clickListener);
    }

    @Override
    public int getItemCount() {
        return farmList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvFarmName;
        CheckBox cbFarmSelect;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvFarmName = itemView.findViewById(R.id.tvFarmName);
            cbFarmSelect = itemView.findViewById(R.id.cbFarmSelect);
        }
    }
}
