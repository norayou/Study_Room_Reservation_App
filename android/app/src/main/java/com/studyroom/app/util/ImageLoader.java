package com.studyroom.app.util;

import android.text.TextUtils;
import android.view.View;
import android.widget.ImageView;

import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.studyroom.app.R;

/** 网络图片加载（Glide），无 URL 时不展示目标视图。 */
public final class ImageLoader {

    private ImageLoader() {
    }

    /**
     * 加载自习室封面；url 为空时隐藏 container。
     *
     * @param container 封面卡片容器，可为 null（仅加载 imageView）
     */
    public static void loadRoomCover(
            android.content.Context context,
            @Nullable String url,
            ImageView imageView,
            @Nullable View container
    ) {
        if (TextUtils.isEmpty(url)) {
            if (container != null) {
                container.setVisibility(View.GONE);
            } else {
                imageView.setVisibility(View.GONE);
            }
            return;
        }
        if (container != null) {
            container.setVisibility(View.VISIBLE);
        }
        imageView.setVisibility(View.VISIBLE);
        Glide.with(context)
                .load(url.trim())
                .placeholder(R.drawable.bg_card_white)
                .error(R.drawable.bg_card_white)
                .centerCrop()
                .into(imageView);
    }
}
