package com.studyroom.app.ui;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.studyroom.app.R;
import com.studyroom.app.api.RoomApi;
import com.studyroom.app.util.ApiTasks;
import com.studyroom.app.data.StudyRoom;
import com.studyroom.app.ui.adapter.GroupedRoomAdapter;
import com.studyroom.app.util.InteractionEffects;
import com.studyroom.app.util.OrderRepository;
import com.studyroom.app.util.StudyRoomListUiHelper;

import java.util.ArrayList;
import java.util.List;

/** 独立全屏入口（带返回键）；首页「查看全部」请走 MainActivity.openRoomList()。 */
public class StudyRoomListActivity extends BaseActivity {
    private final StudyRoomListUiHelper.Filters filters = new StudyRoomListUiHelper.Filters();
    private boolean groupByBuilding = true;
    private List<StudyRoom> allRooms = new ArrayList<>();
    private TextView tvFilterBadge;
    private View filterPanel;
    private TextView btnGroupBuilding;
    private TextView btnGroupFloor;
    private TextView btnClearFilters;
    private View btnFilterSocketYes;
    private View btnFilterSocketNo;
    private View btnFilterSilentYes;
    private View btnFilterSilentNo;
    private View btnFilterOpenYes;
    private View btnFilterClosed;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_study_room_list);
        ((TextView) findViewById(R.id.tvTitle)).setText(t("rooms.title"));
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        ((TextView) findViewById(R.id.tvFilterLabel)).setText(t("rooms.filter"));
        tvFilterBadge = findViewById(R.id.tvFilterBadge);
        filterPanel = findViewById(R.id.filterPanel);
        View btnFilter = findViewById(R.id.btnFilter);
        InteractionEffects.apply(btnFilter);
        btnFilter.setOnClickListener(v ->
                filterPanel.setVisibility(filterPanel.getVisibility() == View.VISIBLE
                        ? View.GONE : View.VISIBLE));

        btnClearFilters = filterPanel.findViewById(R.id.btnClearFilters);
        ((TextView) filterPanel.findViewById(R.id.tvFiltersTitle)).setText(t("rooms.filters"));
        btnClearFilters.setText(t("rooms.clear"));
        btnFilterSocketYes = filterPanel.findViewById(R.id.btnFilterSocketYes);
        btnFilterSocketNo = filterPanel.findViewById(R.id.btnFilterSocketNo);
        btnFilterSilentYes = filterPanel.findViewById(R.id.btnFilterSilentYes);
        btnFilterSilentNo = filterPanel.findViewById(R.id.btnFilterSilentNo);
        btnFilterOpenYes = filterPanel.findViewById(R.id.btnFilterOpenYes);
        btnFilterClosed = filterPanel.findViewById(R.id.btnFilterClosed);
        StudyRoomListUiHelper.setupFilterChip(btnFilterSocketYes, R.drawable.ic_plug_filter,
                t("rooms.hasSocket"));
        StudyRoomListUiHelper.setupFilterChip(btnFilterSocketNo, 0, t("rooms.noSocket"));
        StudyRoomListUiHelper.setupFilterChip(btnFilterSilentYes, R.drawable.ic_volume_x_filter,
                t("rooms.silent"));
        StudyRoomListUiHelper.setupFilterChip(btnFilterSilentNo, R.drawable.ic_volume2_filter,
                t("rooms.notSilent"));
        StudyRoomListUiHelper.setupFilterChip(btnFilterOpenYes, R.drawable.ic_door_open_filter,
                t("rooms.open"));
        StudyRoomListUiHelper.setupFilterChip(btnFilterClosed, 0, t("rooms.closed"));

        wireFilterChip(btnFilterSocketYes, () ->
                filters.socket = StudyRoomListUiHelper.toggle(filters.socket, true));
        wireFilterChip(btnFilterSocketNo, () ->
                filters.socket = StudyRoomListUiHelper.toggle(filters.socket, false));
        wireFilterChip(btnFilterSilentYes, () ->
                filters.silent = StudyRoomListUiHelper.toggle(filters.silent, true));
        wireFilterChip(btnFilterSilentNo, () ->
                filters.silent = StudyRoomListUiHelper.toggle(filters.silent, false));
        wireFilterChip(btnFilterOpenYes, () ->
                filters.open = StudyRoomListUiHelper.toggle(filters.open, true));
        wireFilterChip(btnFilterClosed, () ->
                filters.open = StudyRoomListUiHelper.toggle(filters.open, false));
        btnClearFilters.setOnClickListener(v -> {
            filters.socket = null;
            filters.silent = null;
            filters.open = null;
            refreshList();
        });

        btnGroupBuilding = findViewById(R.id.btnGroupBuilding);
        btnGroupFloor = findViewById(R.id.btnGroupFloor);
        btnGroupBuilding.setText(t("rooms.groupByBuilding"));
        btnGroupFloor.setText(t("rooms.groupByFloor"));
        InteractionEffects.apply(btnGroupBuilding);
        InteractionEffects.apply(btnGroupFloor);
        btnGroupBuilding.setOnClickListener(v -> {
            groupByBuilding = true;
            StudyRoomListUiHelper.highlightGroupButtons(btnGroupBuilding, btnGroupFloor, true, this);
            refreshList();
        });
        btnGroupFloor.setOnClickListener(v -> {
            groupByBuilding = false;
            StudyRoomListUiHelper.highlightGroupButtons(btnGroupBuilding, btnGroupFloor, false, this);
            refreshList();
        });
        StudyRoomListUiHelper.highlightGroupButtons(btnGroupBuilding, btnGroupFloor, groupByBuilding, this);
        reloadRooms();
        refreshList();
    }

    @Override
    protected void onResume() {
        super.onResume();
        reloadRooms();
        refreshList();
    }

    /** 从服务端拉取全部自习室并刷新列表。 */
    private void reloadRooms() {
        ApiTasks.run(this, () -> RoomApi.listRooms(ApiTasks.token(), null, null),
                new ApiTasks.Callback<List<StudyRoom>>() {
                    @Override
                    public void onSuccess(List<StudyRoom> rooms) {
                        allRooms = new ArrayList<>(rooms);
                        refreshList();
                    }

                    @Override
                    public void onError(String message) {
                    }
                });
    }

    /** 筛选 Chip 点击：切换条件并刷新列表。 */
    private void wireFilterChip(View chip, Runnable toggleAction) {
        InteractionEffects.apply(chip);
        chip.setOnClickListener(v -> {
            toggleAction.run();
            refreshList();
        });
    }

    /** 应用筛选与分组方式后重建 RecyclerView。 */
    private void refreshList() {
        List<StudyRoom> filtered = StudyRoomListUiHelper.applyFilters(allRooms, filters);
        StudyRoomListUiHelper.bindFoundText(findViewById(R.id.tvFound), filtered.size(), this);
        StudyRoomListUiHelper.updateFilterBadge(tvFilterBadge, filters);
        updateFilterVisuals();
        RecyclerView rv = findViewById(R.id.rvRooms);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(new GroupedRoomAdapter(filtered, groupByBuilding));
    }

    /** 根据 filters 状态高亮各筛选 Chip 并控制「清除」按钮可见性。 */
    private void updateFilterVisuals() {
        StudyRoomListUiHelper.styleFilterChip(btnFilterSocketYes,
                Boolean.TRUE.equals(filters.socket), this);
        StudyRoomListUiHelper.styleFilterChip(btnFilterSocketNo,
                Boolean.FALSE.equals(filters.socket), this);
        StudyRoomListUiHelper.styleFilterChip(btnFilterSilentYes,
                Boolean.TRUE.equals(filters.silent), this);
        StudyRoomListUiHelper.styleFilterChip(btnFilterSilentNo,
                Boolean.FALSE.equals(filters.silent), this);
        StudyRoomListUiHelper.styleFilterChip(btnFilterOpenYes,
                Boolean.TRUE.equals(filters.open), this);
        StudyRoomListUiHelper.styleFilterChip(btnFilterClosed,
                Boolean.FALSE.equals(filters.open), this);
        btnClearFilters.setVisibility(StudyRoomListUiHelper.activeFilterCount(filters) > 0
                ? View.VISIBLE : View.GONE);
    }
}
