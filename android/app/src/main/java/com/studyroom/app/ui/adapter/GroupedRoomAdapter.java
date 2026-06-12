package com.studyroom.app.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.studyroom.app.R;
import com.studyroom.app.data.StudyRoom;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 按楼栋或楼层分组展示自习室列表（分组标题 + 卡片两种 ViewType）。 */
public class GroupedRoomAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final int TYPE_HEADER = 0;
    private static final int TYPE_ROOM = 1;

    private final List<Object> items = new ArrayList<>();

    /** 将房间按楼栋或楼层分组，扁平化为「分组头 + 房间」列表项。 */
    public GroupedRoomAdapter(List<StudyRoom> rooms, boolean groupByBuilding) {
        Map<String, List<StudyRoom>> groups = new LinkedHashMap<>();
        for (StudyRoom room : rooms) {
            String key = groupByBuilding ? room.building : room.floor;
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(room);
        }
        for (Map.Entry<String, List<StudyRoom>> entry : groups.entrySet()) {
            items.add(entry.getKey() + "|" + entry.getValue().size());
            items.addAll(entry.getValue());
        }
    }

    /** 区分分组标题行与自习室卡片行。 */
    @Override
    public int getItemViewType(int position) {
        return items.get(position) instanceof StudyRoom ? TYPE_ROOM : TYPE_HEADER;
    }

    /** 按 viewType 创建分组头或列表卡片 ViewHolder。 */
    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_HEADER) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_room_section, parent, false);
            return new HeaderHolder(v);
        }
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_room_list_card, parent, false);
        return new ListViewHolder(v);
    }

    /** 绑定分组标题（楼栋/楼层 + 数量）或自习室卡片。 */
    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Object item = items.get(position);
        if (holder instanceof HeaderHolder) {
            String[] parts = ((String) item).split("\\|");
            ((HeaderHolder) holder).tvTitle.setText(parts[0]);
            ((HeaderHolder) holder).tvCount.setText("(" + parts[1] + ")");
        } else {
            bindListRoom((ListViewHolder) holder, (StudyRoom) item);
        }
    }

    /** 绑定列表页自习室卡片数据与点击跳转详情。 */
    private void bindListRoom(ListViewHolder holder, StudyRoom room) {
        com.studyroom.app.util.AppSettingsManager settings =
                com.studyroom.app.util.AppSettingsManager.get();
        holder.tvName.setText(room.name);
        holder.tvLocation.setText(room.location + " · " + room.building + " · " + room.floor);
        holder.tvAvailable.setText(String.valueOf(room.available));
        holder.tvLabel.setText(settings.t("rooms.available"));
        holder.progress.setProgress(room.getProgressPercent());
        holder.tvNotOpen.setVisibility(room.isOpen ? View.GONE : View.VISIBLE);
        holder.tvNotOpen.setText(settings.t("rooms.notOpen"));

        boolean hasTags = room.hasSocket || room.isSilent;
        holder.tagRow.setVisibility(hasTags ? View.VISIBLE : View.GONE);
        holder.layoutTagSocket.setVisibility(room.hasSocket ? View.VISIBLE : View.GONE);
        holder.tvTagSocket.setText(settings.t("rooms.hasSocket"));
        holder.layoutTagSilent.setVisibility(room.isSilent ? View.VISIBLE : View.GONE);
        holder.tvTagSilent.setText(settings.t("rooms.silent"));
        holder.tvCapacity.setText(settings.t("rooms.capacity") + " " + room.total
                + " " + settings.t("rooms.people"));

        com.studyroom.app.util.InteractionEffects.apply(holder.itemView, true);
        holder.itemView.setOnClickListener(v -> {
            android.content.Intent intent = new android.content.Intent(
                    v.getContext(), com.studyroom.app.ui.StudyRoomDetailActivity.class);
            intent.putExtra("roomId", room.id);
            v.getContext().startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    /** 列表页自习室卡片 ViewHolder。 */
    static class ListViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvLocation, tvAvailable, tvLabel, tvNotOpen;
        TextView tvTagSocket, tvTagSilent, tvCapacity;
        View tagRow, layoutTagSocket, layoutTagSilent;
        ProgressBar progress;

        ListViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvRoomName);
            tvLocation = itemView.findViewById(R.id.tvRoomLocation);
            tvAvailable = itemView.findViewById(R.id.tvAvailable);
            tvLabel = itemView.findViewById(R.id.tvAvailableLabel);
            tvNotOpen = itemView.findViewById(R.id.tvNotOpen);
            tagRow = itemView.findViewById(R.id.tagRow);
            layoutTagSocket = itemView.findViewById(R.id.layoutTagSocket);
            layoutTagSilent = itemView.findViewById(R.id.layoutTagSilent);
            tvTagSocket = itemView.findViewById(R.id.tvTagSocket);
            tvTagSilent = itemView.findViewById(R.id.tvTagSilent);
            tvCapacity = itemView.findViewById(R.id.tvCapacity);
            progress = itemView.findViewById(R.id.progressRoom);
        }
    }

    /** 分组标题行 ViewHolder。 */
    static class HeaderHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvCount;

        HeaderHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvSectionTitle);
            tvCount = itemView.findViewById(R.id.tvSectionCount);
        }
    }
}
