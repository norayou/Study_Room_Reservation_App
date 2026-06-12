package com.studyroom.app.ui.fragment;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.studyroom.app.R;
import com.studyroom.app.api.MessageApi;
import com.studyroom.app.data.MessageItem;
import com.studyroom.app.ui.adapter.MessageAdapter;
import com.studyroom.app.util.ApiTasks;
import com.studyroom.app.util.AppSettingsManager;
import com.studyroom.app.util.MessageMapper;

import java.util.ArrayList;
import java.util.List;

/** 消息中心：展示系统通知列表，点击弹出详情并可标记已读/未读。 */
public class MessagesFragment extends BaseFragment {
    private MessageAdapter adapter;
    private TextView tvUnread;
    private TextView tvUnreadBadge;
    private View emptyMessages;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_messages, container, false);
    }

    @Override
    protected void bindLocalizedTexts(@NonNull View view) {
        AppSettingsManager settings = AppSettingsManager.get();
        ((TextView) view.findViewById(R.id.tvMessagesTitle)).setText(settings.t("messages.title"));
        tvUnread = view.findViewById(R.id.tvUnread);
        tvUnreadBadge = view.findViewById(R.id.tvUnreadBadge);
        emptyMessages = view.findViewById(R.id.emptyMessages);
        ((TextView) view.findViewById(R.id.tvEmptyTitle)).setText(settings.t("messages.noMessages"));
        ((TextView) view.findViewById(R.id.tvEmptyHint)).setText(settings.t("messages.showHere"));

        if (adapter == null) {
            RecyclerView rv = view.findViewById(R.id.rvMessages);
            rv.setLayoutManager(new LinearLayoutManager(requireContext()));
            adapter = new MessageAdapter(new ArrayList<>());
            adapter.setOnMessageClickListener(this::onMessageClick);
            rv.setAdapter(adapter);
            loadMessages();
        } else {
            adapter.notifyDataSetChanged();
            updateUnreadBadgeFromList(adapter.getMessagesSnapshot());
        }
    }

    /** 点击消息：弹出详情窗口，未读消息自动标记已读。 */
    private void onMessageClick(MessageItem message, int position) {
        showMessageDetailDialog(message, position);
        if (!message.isRead) {
            markMessageRead(message, position);
        }
    }

    private void showMessageDetailDialog(MessageItem message, int position) {
        AppSettingsManager settings = AppSettingsManager.get();
        MessageMapper.DisplayText text = MessageMapper.localize(message);

        Dialog dialog = new Dialog(requireContext());
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        View content = getLayoutInflater().inflate(R.layout.dialog_message_detail, null);
        dialog.setContentView(content);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        TextView tvTitle = content.findViewById(R.id.tvMessageDialogTitle);
        TextView tvTime = content.findViewById(R.id.tvMessageDialogTime);
        TextView tvBody = content.findViewById(R.id.tvMessageDialogContent);
        TextView btnToggleRead = content.findViewById(R.id.btnMessageToggleRead);
        TextView btnClose = content.findViewById(R.id.btnMessageClose);

        tvTitle.setText(text.title);
        tvTime.setText(text.time);
        tvBody.setText(text.content);
        btnClose.setText(settings.t("messages.close"));

        Runnable refreshToggleLabel = () -> {
            if (message.isRead) {
                btnToggleRead.setText(settings.t("messages.markUnread"));
                btnToggleRead.setVisibility(View.VISIBLE);
            } else {
                btnToggleRead.setText(settings.t("messages.markRead"));
                btnToggleRead.setVisibility(View.VISIBLE);
            }
        };
        refreshToggleLabel.run();

        btnToggleRead.setOnClickListener(v -> {
            if (message.isRead) {
                markMessageUnread(message, position, refreshToggleLabel);
            } else {
                markMessageRead(message, position);
                refreshToggleLabel.run();
            }
        });
        btnClose.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private void markMessageRead(MessageItem message, int position) {
        ApiTasks.run(this, () -> {
            MessageApi.markRead(ApiTasks.token(), message.id);
            return true;
        }, new ApiTasks.Callback<Boolean>() {
            @Override
            public void onSuccess(Boolean ignored) {
                message.isRead = true;
                notifyMessageChanged(position);
            }

            @Override
            public void onError(String msg) {
            }
        });
    }

    private void markMessageUnread(MessageItem message, int position, Runnable onSuccessUi) {
        ApiTasks.run(this, () -> {
            MessageApi.markUnread(ApiTasks.token(), message.id);
            return true;
        }, new ApiTasks.Callback<Boolean>() {
            @Override
            public void onSuccess(Boolean ignored) {
                message.isRead = false;
                notifyMessageChanged(position);
                if (onSuccessUi != null) {
                    onSuccessUi.run();
                }
            }

            @Override
            public void onError(String msg) {
            }
        });
    }

    private void notifyMessageChanged(int position) {
        if (adapter != null && position >= 0) {
            adapter.notifyItemChanged(position);
            updateUnreadBadgeFromList(adapter.getMessagesSnapshot());
        }
    }

    /** 从服务端拉取消息列表并更新空状态。 */
    private void loadMessages() {
        ApiTasks.run(this, () -> MessageApi.listMessages(ApiTasks.token()),
                new ApiTasks.Callback<List<MessageItem>>() {
                    @Override
                    public void onSuccess(List<MessageItem> messages) {
                        if (adapter != null) {
                            adapter.setMessages(messages);
                        }
                        updateUnreadBadgeFromList(messages);
                        boolean empty = messages == null || messages.isEmpty();
                        if (emptyMessages != null) {
                            emptyMessages.setVisibility(empty ? View.VISIBLE : View.GONE);
                        }
                    }

                    @Override
                    public void onError(String message) {
                    }
                });
    }

    /** 根据列表统计未读数，更新顶部文案与角标。 */
    private void updateUnreadBadgeFromList(List<MessageItem> messages) {
        if (tvUnread == null || tvUnreadBadge == null) {
            return;
        }
        int unread = 0;
        if (messages != null) {
            for (MessageItem item : messages) {
                if (!item.isRead) {
                    unread++;
                }
            }
        }
        if (unread > 0) {
            tvUnread.setText(unread + " " + AppSettingsManager.get().t("messages.unread"));
            tvUnreadBadge.setVisibility(View.VISIBLE);
            tvUnreadBadge.setText(String.valueOf(unread));
        } else {
            tvUnread.setText(AppSettingsManager.get().t("messages.noUnread"));
            tvUnreadBadge.setVisibility(View.GONE);
        }
    }

    /** 回到消息页时重新拉取列表与未读角标。 */
    @Override
    public void onResume() {
        super.onResume();
        loadMessages();
    }
}
