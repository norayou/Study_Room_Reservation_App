package com.studyroom.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.constraintlayout.helper.widget.Flow;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.constraintlayout.widget.ConstraintLayout.LayoutParams;

import com.studyroom.app.R;
import com.studyroom.app.api.RoomApi;
import com.studyroom.app.data.StudyRoom;
import com.studyroom.app.util.ApiTasks;
import com.studyroom.app.util.FavoriteRepository;
import com.studyroom.app.util.ImageLoader;
import com.studyroom.app.util.InteractionEffects;

import java.util.ArrayList;
import java.util.List;

/** 自习室详情：展示容量/热度/标签，支持收藏与跳转选座页。 */
public class StudyRoomDetailActivity extends BaseActivity {
    private boolean isFavorite;
    private int roomId;
    private StudyRoom room;
    private TextView tvAvailableBig;
    private ProgressBar progressRoom;
    private ImageView ivFavorite;
    private ConstraintLayout tagsContainer;
    private Flow tagsFlow;
    private final List<Integer> tagViewIds = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_study_room_detail);
        roomId = getIntent().getIntExtra("roomId", 1);
        tvAvailableBig = findViewById(R.id.tvAvailableBig);
        progressRoom = findViewById(R.id.progress);
        tagsContainer = findViewById(R.id.tagsContainer);
        tagsFlow = findViewById(R.id.tagsFlow);

        View btnBack = findViewById(R.id.btnBack);
        InteractionEffects.apply(btnBack);
        btnBack.setOnClickListener(v -> finish());

        ivFavorite = findViewById(R.id.ivFavorite);
        isFavorite = FavoriteRepository.get().isFavorite(roomId);
        updateFavoriteIcon();
        View btnFavorite = findViewById(R.id.btnFavorite);
        InteractionEffects.apply(btnFavorite);
        btnFavorite.setOnClickListener(v -> ApiTasks.run(this, () -> {
            boolean added = FavoriteRepository.get().toggle(ApiTasks.token(), roomId);
            return added;
        }, new ApiTasks.Callback<Boolean>() {
            @Override
            public void onSuccess(Boolean added) {
                isFavorite = added;
                updateFavoriteIcon();
                Toast.makeText(StudyRoomDetailActivity.this,
                        t(isFavorite ? "toast.favoriteAdded" : "toast.favoriteRemoved"),
                        Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String message) {
                Toast.makeText(StudyRoomDetailActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        }));

        TextView tvBookNow = findViewById(R.id.tvBookNow);
        tvBookNow.setText(t("roomDetail.bookNow"));
        View btnBook = findViewById(R.id.btnBook);
        InteractionEffects.apply(btnBook, true);
        btnBook.setOnClickListener(v -> {
            startActivity(new Intent(this, SeatSelectionActivity.class)
                    .putExtra("roomId", roomId));
        });

        loadRoom();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadRoom();
    }

    /** 拉取自习室详情并刷新 UI 与收藏状态。 */
    private void loadRoom() {
        ApiTasks.run(this, () -> RoomApi.getRoom(ApiTasks.token(), roomId, null, null),
                new ApiTasks.Callback<StudyRoom>() {
                    @Override
                    public void onSuccess(StudyRoom loaded) {
                        room = loaded;
                        isFavorite = FavoriteRepository.get().isFavorite(roomId);
                        updateFavoriteIcon();
                        bindRoomData();
                    }

                    @Override
                    public void onError(String message) {
                    }
                });
    }

    /** 根据 isFavorite 切换星标图标。 */
    private void updateFavoriteIcon() {
        ivFavorite.setImageResource(isFavorite
                ? R.drawable.ic_star_filled_yellow
                : R.drawable.ic_star_white);
    }

    /** 将 room 数据绑定到详情页各文本、进度条与环境标签。 */
    private void bindRoomData() {
        if (room == null) {
            return;
        }
        ((TextView) findViewById(R.id.tvRoomName)).setText(room.name);
        ImageLoader.loadRoomCover(
                this,
                room.coverImageUrl,
                findViewById(R.id.ivRoomCover),
                findViewById(R.id.cardRoomCover));
        ((TextView) findViewById(R.id.tvLocation)).setText(
                room.location + " · " + room.building + " · " + room.floor);
        ((TextView) findViewById(R.id.tvTotalBig)).setText(" / " + room.total);
        ((TextView) findViewById(R.id.tvRemainingLabel)).setText(t("roomDetail.remaining"));
        ((TextView) findViewById(R.id.tvCanBook)).setText(t("roomDetail.canBook"));

        ((TextView) findViewById(R.id.tvHeatLabel)).setText(t("roomDetail.todayHeat"));
        ((TextView) findViewById(R.id.tvHeat)).setText(room.todayHeat + "%");
        ((TextView) findViewById(R.id.tvCapacityLabel)).setText(t("roomDetail.totalCapacity"));
        ((TextView) findViewById(R.id.tvCapacityValue)).setText(String.valueOf(room.total));
        ((TextView) findViewById(R.id.tvBookedLabel)).setText(t("roomDetail.booked"));

        ((TextView) findViewById(R.id.tvBasicInfo)).setText(t("roomDetail.basicInfo"));
        LinearLayout infoRows = findViewById(R.id.infoRowsContainer);
        infoRows.removeAllViews();
        addInfoRow(infoRows, R.drawable.bg_icon_box_orange_light, R.drawable.ic_clock_orange,
                t("roomDetail.openTime"), room.openTime);
        addInfoRow(infoRows, R.drawable.bg_icon_box_blue_light, R.drawable.ic_users_blue,
                t("roomDetail.totalCapacity"), room.total + " " + t("rooms.people"));
        addInfoRow(infoRows, R.drawable.bg_icon_box_green_light, R.drawable.ic_map_pin_green,
                t("roomDetail.location"), room.description);

        clearDynamicTags();
        ((TextView) findViewById(R.id.tvTagsTitle)).setText(t("roomDetail.tags"));
        if (room.hasSocket) {
            addTag(t("roomDetail.withSocket"), R.drawable.bg_tag_blue, R.color.blue_600,
                    R.drawable.ic_plug_blue_16);
        }
        if (room.isSilent) {
            addTag(t("roomDetail.silentArea"), R.drawable.bg_tag_green, R.color.green_600,
                    R.drawable.ic_volume_x_green_16);
        }
        addTag(t("roomDetail.airConditioned"), R.drawable.bg_tag_purple, R.color.purple_600, 0);
        addTag(t("roomDetail.goodLighting"), R.drawable.bg_tag_orange_detail, R.color.orange_600, 0);

        tvAvailableBig.setText(String.valueOf(room.available));
        progressRoom.setProgress(room.getProgressPercent());
        ((TextView) findViewById(R.id.tvBookedValue)).setText(String.valueOf(room.getBookedCount()));
    }

    /** 只移除动态标签，保留布局中的 Flow，避免 removeAllViews 导致详情页闪退。 */
    private void clearDynamicTags() {
        if (tagsFlow != null) {
            tagsFlow.setReferencedIds(new int[0]);
        }
        for (int viewId : new ArrayList<>(tagViewIds)) {
            View child = tagsContainer.findViewById(viewId);
            if (child != null) {
                tagsContainer.removeView(child);
            }
        }
        tagViewIds.clear();
    }

    /** 向基本信息区添加一行图标+标签+值。 */
    private void addInfoRow(LinearLayout parent, int boxBg, int iconRes, String label, String value) {
        View row = LayoutInflater.from(this).inflate(R.layout.item_detail_info_row, parent, false);
        row.findViewById(R.id.iconBox).setBackgroundResource(boxBg);
        ((ImageView) row.findViewById(R.id.ivInfoIcon)).setImageResource(iconRes);
        ((TextView) row.findViewById(R.id.tvInfoLabel)).setText(label);
        ((TextView) row.findViewById(R.id.tvInfoValue)).setText(value);
        parent.addView(row);
    }

    /** 动态添加环境标签并更新 ConstraintLayout Flow 引用。 */
    private void addTag(String text, int bgDrawable, int textColor, int iconRes) {
        float density = getResources().getDisplayMetrics().density;
        View tag = LayoutInflater.from(this).inflate(R.layout.item_env_tag, tagsContainer, false);
        int tagId = View.generateViewId();
        tag.setId(tagId);

        int padH = (int) (16 * density);
        int padV = (int) (8 * density);
        tag.setPadding(padH, padV, padH, padV);
        tag.setBackgroundResource(bgDrawable);

        ImageView iv = tag.findViewById(R.id.ivTagIcon);
        TextView tv = tag.findViewById(R.id.tvTagLabel);
        tv.setText(text);
        tv.setTextColor(getColor(textColor));
        tv.setTextSize(13f);

        if (iconRes != 0) {
            iv.setVisibility(View.VISIBLE);
            iv.setImageResource(iconRes);
            int iconSize = (int) (16 * density);
            LinearLayout.LayoutParams iconLp = (LinearLayout.LayoutParams) iv.getLayoutParams();
            iconLp.width = iconSize;
            iconLp.height = iconSize;
            iv.setLayoutParams(iconLp);

            LinearLayout.LayoutParams textLp = (LinearLayout.LayoutParams) tv.getLayoutParams();
            textLp.setMarginStart((int) (8 * density));
            tv.setLayoutParams(textLp);
        }

        LayoutParams lp = new LayoutParams(
                LayoutParams.WRAP_CONTENT,
                LayoutParams.WRAP_CONTENT);
        tag.setLayoutParams(lp);
        tagViewIds.add(tagId);
        tagsContainer.addView(tag);
        int[] ids = new int[tagViewIds.size()];
        for (int i = 0; i < tagViewIds.size(); i++) {
            ids[i] = tagViewIds.get(i);
        }
        if (tagsFlow != null) {
            tagsFlow.setReferencedIds(ids);
        }
    }
}
