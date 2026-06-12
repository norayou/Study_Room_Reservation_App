package com.studyroom.app.ui.adapter;

import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.studyroom.app.R;
import com.studyroom.app.data.StudyRoom;
import com.studyroom.app.ui.StudyRoomDetailActivity;
import com.studyroom.app.util.AppSettingsManager;
import com.studyroom.app.util.InteractionEffects;

import java.util.ArrayList;
import java.util.List;

/**
 * 自习室卡片 Adapter，用于首页横向列表与列表页；点击跳转详情页并传递 roomId。
 */
public class RoomAdapter extends RecyclerView.Adapter<RoomAdapter.ViewHolder> {
    /** 首页紧凑卡片 vs 列表页完整卡片。 */
    public enum DisplayMode { HOME, LIST }

    private final List<StudyRoom> rooms;
    private final DisplayMode mode;

    /** @param mode 首页紧凑卡片或列表页完整卡片布局。 */
    public RoomAdapter(List<StudyRoom> rooms, DisplayMode mode) {
        this.rooms = new ArrayList<>(rooms);
        this.mode = mode;
    }

    /** 刷新列表数据并通知 RecyclerView 全量更新。 */
    public void updateRooms(List<StudyRoom> updatedRooms) {
        rooms.clear();
        rooms.addAll(updatedRooms);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_room_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        bindRoom(holder, rooms.get(position), mode);
    }

    /** 将自习室数据绑定到卡片根视图（无 ViewHolder 时的便捷入口）。 */
    public static void bindRoom(@NonNull View itemView, StudyRoom room, DisplayMode mode) {
        bindRoom(new ViewHolder(itemView), room, mode);
    }

    /** 按 HOME/LIST 模式绑定卡片字段与点击跳转详情。 */
    public static void bindRoom(@NonNull ViewHolder holder, StudyRoom room, DisplayMode mode) {
        AppSettingsManager settings = AppSettingsManager.get();
        holder.tvName.setText(room.name);
        holder.tvAvailable.setText(String.valueOf(room.available));
        holder.tvTotal.setText(" / " + room.total);
        holder.tvLabel.setText(settings.t(mode == DisplayMode.HOME ? "home.available" : "rooms.available"));
        holder.progress.setProgress(room.getProgressPercent());

        if (mode == DisplayMode.HOME) {
            holder.tvFloor.setText(room.floor);
            holder.tvLocation.setVisibility(View.GONE);
            holder.tagRow.setVisibility(View.GONE);
            holder.tvCapacity.setVisibility(View.GONE);
            holder.tvNotOpen.setVisibility(View.GONE);
            holder.tvHotBadge.setVisibility(room.hot ? View.VISIBLE : View.GONE);
            if (room.hot) {
                holder.tvHotBadge.setText(settings.t("home.hotLabel"));
            }
        } else {
            holder.tvFloor.setVisibility(View.GONE);
            holder.tvLocation.setVisibility(View.VISIBLE);
            holder.tvLocation.setText(room.location + " · " + room.building + " · " + room.floor);
            holder.tvHotBadge.setVisibility(View.GONE);
            holder.tvNotOpen.setVisibility(room.isOpen ? View.GONE : View.VISIBLE);
            holder.tvNotOpen.setText(settings.t("rooms.notOpen"));
            holder.tagRow.setVisibility(View.VISIBLE);
            holder.tvTagSocket.setVisibility(room.hasSocket ? View.VISIBLE : View.GONE);
            holder.tvTagSocket.setText(settings.t("rooms.hasSocket"));
            holder.tvTagSilent.setVisibility(room.isSilent ? View.VISIBLE : View.GONE);
            holder.tvTagSilent.setText(settings.t("rooms.silent"));
            holder.tvCapacity.setVisibility(View.VISIBLE);
            holder.tvCapacity.setText(settings.t("rooms.capacity") + " " + room.total + " " + settings.t("rooms.people"));
        }

        InteractionEffects.apply(holder.itemView, true);
        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(v.getContext(), StudyRoomDetailActivity.class);
            intent.putExtra("roomId", room.id);
            v.getContext().startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return rooms.size();
    }

    /** 自习室卡片控件引用。 */
    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvFloor, tvLocation, tvAvailable, tvTotal, tvLabel, tvHotBadge, tvNotOpen;
        TextView tvTagSocket, tvTagSilent, tvCapacity;
        View tagRow;
        ProgressBar progress;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvRoomName);
            tvFloor = itemView.findViewById(R.id.tvRoomFloor);
            tvLocation = itemView.findViewById(R.id.tvRoomLocation);
            tvAvailable = itemView.findViewById(R.id.tvAvailable);
            tvTotal = itemView.findViewById(R.id.tvTotal);
            tvLabel = itemView.findViewById(R.id.tvAvailableLabel);
            tvHotBadge = itemView.findViewById(R.id.tvHotBadge);
            tvNotOpen = itemView.findViewById(R.id.tvNotOpen);
            tagRow = itemView.findViewById(R.id.tagRow);
            tvTagSocket = itemView.findViewById(R.id.tvTagSocket);
            tvTagSilent = itemView.findViewById(R.id.tvTagSilent);
            tvCapacity = itemView.findViewById(R.id.tvCapacity);
            progress = itemView.findViewById(R.id.progressRoom);
        }
    }
}
