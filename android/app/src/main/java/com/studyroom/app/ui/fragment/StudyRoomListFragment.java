package com.studyroom.app.ui.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.studyroom.app.R;
import com.studyroom.app.api.RoomApi;
import com.studyroom.app.util.ApiTasks;
import com.studyroom.app.data.StudyRoom;
import com.studyroom.app.ui.adapter.GroupedRoomAdapter;
import com.studyroom.app.util.AppSettingsManager;
import com.studyroom.app.util.InteractionEffects;
import com.studyroom.app.util.OrderRepository;
import com.studyroom.app.util.StudyRoomListUiHelper;

import java.util.ArrayList;
import java.util.List;

/** 自习室列表（带筛选与按楼栋/楼层分组），从首页或主导航进入。 */
public class StudyRoomListFragment extends BaseFragment {
    private final StudyRoomListUiHelper.Filters filters = new StudyRoomListUiHelper.Filters();
    private boolean groupByBuilding = true;
    private List<StudyRoom> allRooms = new ArrayList<>();
    private boolean uiInitialized;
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

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_study_room_list, container, false);
    }

    @Override
    protected void bindLocalizedTexts(@NonNull View view) {
        AppSettingsManager settings = AppSettingsManager.get();
        ((TextView) view.findViewById(R.id.tvTitle)).setText(settings.t("rooms.title"));
        ((TextView) view.findViewById(R.id.tvFilterLabel)).setText(settings.t("rooms.filter"));

        if (!uiInitialized) {
            uiInitialized = true;
            tvFilterBadge = view.findViewById(R.id.tvFilterBadge);
            filterPanel = view.findViewById(R.id.filterPanel);
            View btnFilter = view.findViewById(R.id.btnFilter);
            InteractionEffects.apply(btnFilter);
            btnFilter.setOnClickListener(v ->
                    filterPanel.setVisibility(filterPanel.getVisibility() == View.VISIBLE
                            ? View.GONE : View.VISIBLE));

            btnClearFilters = filterPanel.findViewById(R.id.btnClearFilters);
            btnFilterSocketYes = filterPanel.findViewById(R.id.btnFilterSocketYes);
            btnFilterSocketNo = filterPanel.findViewById(R.id.btnFilterSocketNo);
            btnFilterSilentYes = filterPanel.findViewById(R.id.btnFilterSilentYes);
            btnFilterSilentNo = filterPanel.findViewById(R.id.btnFilterSilentNo);
            btnFilterOpenYes = filterPanel.findViewById(R.id.btnFilterOpenYes);
            btnFilterClosed = filterPanel.findViewById(R.id.btnFilterClosed);

            wireFilterChip(btnFilterSocketYes, () -> {
                filters.socket = StudyRoomListUiHelper.toggle(filters.socket, true);
            });
            wireFilterChip(btnFilterSocketNo, () -> {
                filters.socket = StudyRoomListUiHelper.toggle(filters.socket, false);
            });
            wireFilterChip(btnFilterSilentYes, () -> {
                filters.silent = StudyRoomListUiHelper.toggle(filters.silent, true);
            });
            wireFilterChip(btnFilterSilentNo, () -> {
                filters.silent = StudyRoomListUiHelper.toggle(filters.silent, false);
            });
            wireFilterChip(btnFilterOpenYes, () -> {
                filters.open = StudyRoomListUiHelper.toggle(filters.open, true);
            });
            wireFilterChip(btnFilterClosed, () -> {
                filters.open = StudyRoomListUiHelper.toggle(filters.open, false);
            });
            btnClearFilters.setOnClickListener(v -> {
                filters.socket = null;
                filters.silent = null;
                filters.open = null;
                refreshList(view);
            });

            btnGroupBuilding = view.findViewById(R.id.btnGroupBuilding);
            btnGroupFloor = view.findViewById(R.id.btnGroupFloor);
            InteractionEffects.apply(btnGroupBuilding);
            InteractionEffects.apply(btnGroupFloor);
            btnGroupBuilding.setOnClickListener(v -> {
                groupByBuilding = true;
                StudyRoomListUiHelper.highlightGroupButtons(
                        btnGroupBuilding, btnGroupFloor, true, requireContext());
                refreshList(view);
            });
            btnGroupFloor.setOnClickListener(v -> {
                groupByBuilding = false;
                StudyRoomListUiHelper.highlightGroupButtons(
                        btnGroupBuilding, btnGroupFloor, false, requireContext());
                refreshList(view);
            });
        }

        ((TextView) filterPanel.findViewById(R.id.tvFiltersTitle)).setText(settings.t("rooms.filters"));
        btnClearFilters.setText(settings.t("rooms.clear"));
        StudyRoomListUiHelper.setupFilterChip(btnFilterSocketYes, R.drawable.ic_plug_filter,
                settings.t("rooms.hasSocket"));
        StudyRoomListUiHelper.setupFilterChip(btnFilterSocketNo, 0,
                settings.t("rooms.noSocket"));
        StudyRoomListUiHelper.setupFilterChip(btnFilterSilentYes, R.drawable.ic_volume_x_filter,
                settings.t("rooms.silent"));
        StudyRoomListUiHelper.setupFilterChip(btnFilterSilentNo, R.drawable.ic_volume2_filter,
                settings.t("rooms.notSilent"));
        StudyRoomListUiHelper.setupFilterChip(btnFilterOpenYes, R.drawable.ic_door_open_filter,
                settings.t("rooms.open"));
        StudyRoomListUiHelper.setupFilterChip(btnFilterClosed, 0,
                settings.t("rooms.closed"));
        btnGroupBuilding.setText(settings.t("rooms.groupByBuilding"));
        btnGroupFloor.setText(settings.t("rooms.groupByFloor"));
        StudyRoomListUiHelper.highlightGroupButtons(
                btnGroupBuilding, btnGroupFloor, groupByBuilding, requireContext());
        allRooms = new ArrayList<>();
        refreshList(view);
        loadRooms();
    }

    /** 从服务端拉取全部自习室并刷新列表。 */
    private void loadRooms() {
        ApiTasks.run(this, () -> RoomApi.listRooms(ApiTasks.token(), null, null),
                new ApiTasks.Callback<List<StudyRoom>>() {
                    @Override
                    public void onSuccess(List<StudyRoom> rooms) {
                        allRooms = new ArrayList<>(rooms);
                        if (getView() != null) {
                            refreshList(getView());
                        }
                    }

                    @Override
                    public void onError(String message) {
                    }
                });
    }

    @Override
    public void onResume() {
        super.onResume();
        if (uiInitialized) {
            loadRooms();
        }
    }

    @Override
    public void onDestroyView() {
        uiInitialized = false;
        super.onDestroyView();
    }

    /** 筛选 Chip 点击：切换条件并刷新列表。 */
    private void wireFilterChip(View chip, Runnable toggleAction) {
        InteractionEffects.apply(chip);
        chip.setOnClickListener(v -> {
            toggleAction.run();
            refreshList(requireView());
        });
    }

    /** 应用筛选与分组方式后重建 RecyclerView。 */
    private void refreshList(View root) {
        List<StudyRoom> filtered = StudyRoomListUiHelper.applyFilters(allRooms, filters);
        StudyRoomListUiHelper.bindFoundText(root.findViewById(R.id.tvFound),
                filtered.size(), requireContext());
        StudyRoomListUiHelper.updateFilterBadge(tvFilterBadge, filters);
        updateFilterVisuals();
        RecyclerView rv = root.findViewById(R.id.rvRooms);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(new GroupedRoomAdapter(filtered, groupByBuilding));
    }

    /** 根据 filters 状态高亮各筛选 Chip 并控制「清除」按钮可见性。 */
    private void updateFilterVisuals() {
        StudyRoomListUiHelper.styleFilterChip(btnFilterSocketYes,
                Boolean.TRUE.equals(filters.socket), requireContext());
        StudyRoomListUiHelper.styleFilterChip(btnFilterSocketNo,
                Boolean.FALSE.equals(filters.socket), requireContext());
        StudyRoomListUiHelper.styleFilterChip(btnFilterSilentYes,
                Boolean.TRUE.equals(filters.silent), requireContext());
        StudyRoomListUiHelper.styleFilterChip(btnFilterSilentNo,
                Boolean.FALSE.equals(filters.silent), requireContext());
        StudyRoomListUiHelper.styleFilterChip(btnFilterOpenYes,
                Boolean.TRUE.equals(filters.open), requireContext());
        StudyRoomListUiHelper.styleFilterChip(btnFilterClosed,
                Boolean.FALSE.equals(filters.open), requireContext());
        btnClearFilters.setVisibility(StudyRoomListUiHelper.activeFilterCount(filters) > 0
                ? View.VISIBLE : View.GONE);
    }
}
