package com.sc.aipdriver.activities.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.sc.aipdriver.R;
import com.sc.aipdriver.activities.models.PendingTransferItem;

import java.util.ArrayList;
import java.util.List;

public class PendingTransferAdapter extends RecyclerView.Adapter<PendingTransferAdapter.ViewHolder> {

    private List<PendingTransferItem> itemList;
    private OnPendingTransferActionListener listener;

    public interface OnPendingTransferActionListener {
        void onAccept(PendingTransferItem item);
        void onCancel(PendingTransferItem item);
    }

    public PendingTransferAdapter(List<PendingTransferItem> itemList, OnPendingTransferActionListener listener) {
        this.itemList = itemList != null ? itemList : new ArrayList<>();
        this.listener = listener;
    }

    public void updateData(List<PendingTransferItem> newItemList) {
        this.itemList = newItemList != null ? newItemList : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_pending_transfer, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        PendingTransferItem item = itemList.get(position);

        holder.tvFarmNames.setText(item.getFormattedFarmNames());
        holder.tvFromDriver.setText("From: " + (item.getFromDriverName() != null ? item.getFromDriverName() : ""));
        
        String farmName = getFarmNameDisplay(item);
        holder.tvRouteAndOrders.setText("Farm: " + farmName + " | Orders: " + (item.getTotalOrders() != null ? item.getTotalOrders() : 0));
        
        holder.tvLocation.setText("Loc: " + (item.getFinishingLocation() != null ? item.getFinishingLocation() : ""));
        holder.tvDate.setText("Date: " + (item.getOrderDate() != null ? item.getOrderDate() : ""));

        holder.btnAccept.setOnClickListener(v -> {
            if (listener != null) {
                listener.onAccept(item);
            }
        });

        holder.btnCancel.setOnClickListener(v -> {
            if (listener != null) {
                listener.onCancel(item);
            }
        });
    }

    private String getFarmNameDisplay(PendingTransferItem item) {
        if (item.getFarmNames() != null && !item.getFarmNames().trim().isEmpty()) {
            return item.getFarmNames().trim();
        } else if (item.getFarms() != null && !item.getFarms().isEmpty()) {
            return android.text.TextUtils.join(", ", item.getFarms());
        } else if (item.getFarmList() != null && !item.getFarmList().isEmpty()) {
            return android.text.TextUtils.join(", ", item.getFarmList());
        } else if (item.getRouteName() != null && !item.getRouteName().trim().isEmpty()) {
            return item.getRouteName().trim();
        }
        return "";
    }

    @Override
    public int getItemCount() {
        return itemList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvFarmNames;
        TextView tvStatusBadge;
        TextView tvFromDriver;
        TextView tvRouteAndOrders;
        TextView tvLocation;
        TextView tvDate;
        Button btnCancel;
        Button btnAccept;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvFarmNames = itemView.findViewById(R.id.tvFarmNames);
            tvStatusBadge = itemView.findViewById(R.id.tvStatusBadge);
            tvFromDriver = itemView.findViewById(R.id.tvFromDriver);
            tvRouteAndOrders = itemView.findViewById(R.id.tvRouteAndOrders);
            tvLocation = itemView.findViewById(R.id.tvLocation);
            tvDate = itemView.findViewById(R.id.tvDate);
            btnCancel = itemView.findViewById(R.id.btnCancel);
            btnAccept = itemView.findViewById(R.id.btnAccept);
        }
    }
}
