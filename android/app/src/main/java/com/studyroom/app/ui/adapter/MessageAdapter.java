package com.studyroom.app.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import com.google.android.material.card.MaterialCardView;
import androidx.recyclerview.widget.RecyclerView;

import com.studyroom.app.R;
import com.studyroom.app.data.MessageItem;
import com.studyroom.app.util.MessageMapper;

import java.util.ArrayList;
import java.util.List;

/** 消息列表 Adapter：区分已读/未读样式，点击回调用于标记已读。 */
public class MessageAdapter extends RecyclerView.Adapter<MessageAdapter.ViewHolder> {
    /** 消息项点击回调（通常用于标记已读）。 */
    public interface OnMessageClickListener {
        void onMessageClick(MessageItem message, int position);
    }

    private final List<MessageItem> messages;
    private OnMessageClickListener listener;

    public MessageAdapter(List<MessageItem> messages) {
        this.messages = messages;
    }

    /** 替换列表数据并全量刷新。 */
    public void setMessages(List<MessageItem> newMessages) {
        messages.clear();
        if (newMessages != null) {
            messages.addAll(newMessages);
        }
        notifyDataSetChanged();
    }

    /** 返回当前列表副本，供未读统计等使用。 */
    public List<MessageItem> getMessagesSnapshot() {
        return new ArrayList<>(messages);
    }

    /** 设置消息项点击监听（标记已读等）。 */
    public void setOnMessageClickListener(OnMessageClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_message, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        MessageItem m = messages.get(position);
        MessageMapper.DisplayText text = MessageMapper.localize(m);
        h.tvTitle.setText(text.title);
        h.tvContent.setText(text.content);
        h.tvTime.setText(text.time);
        h.unreadDot.setVisibility(m.isRead ? View.GONE : View.VISIBLE);

        int iconBg = R.drawable.bg_message_icon_orange;
        int iconRes = R.drawable.ic_alert_orange;
        if ("success".equals(m.type)) {
            iconBg = R.drawable.bg_message_icon_green;
            iconRes = R.drawable.ic_check_green;
        } else if ("info".equals(m.type)) {
            iconBg = R.drawable.bg_message_icon_blue;
            iconRes = R.drawable.ic_info_blue;
        }
        h.iconBox.setBackgroundResource(iconBg);
        h.ivTypeIcon.setImageResource(iconRes);

        if (m.isRead) {
            h.messageCard.setStrokeWidth(0);
        } else {
            float density = h.itemView.getResources().getDisplayMetrics().density;
            h.messageCard.setStrokeWidth((int) (2 * density));
            h.messageCard.setStrokeColor(h.itemView.getContext().getColor(R.color.orange_200));
        }

        h.itemView.setOnClickListener(v -> {
            if (listener != null) {
                int pos = h.getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) {
                    listener.onMessageClick(m, pos);
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView messageCard;
        View messageRoot, iconBox, unreadDot;
        ImageView ivTypeIcon;
        TextView tvTitle, tvContent, tvTime;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            messageCard = itemView.findViewById(R.id.messageCard);
            messageRoot = itemView.findViewById(R.id.messageRoot);
            iconBox = itemView.findViewById(R.id.iconBox);
            ivTypeIcon = itemView.findViewById(R.id.ivTypeIcon);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvContent = itemView.findViewById(R.id.tvContent);
            tvTime = itemView.findViewById(R.id.tvTime);
            unreadDot = itemView.findViewById(R.id.unreadDot);
        }
    }
}
