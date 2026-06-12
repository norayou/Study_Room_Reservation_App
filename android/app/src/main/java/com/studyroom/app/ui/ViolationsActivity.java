package com.studyroom.app.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.studyroom.app.R;
import com.studyroom.app.api.UserApi;
import com.studyroom.app.api.ViolationApi;
import com.studyroom.app.data.Violation;
import com.studyroom.app.ui.adapter.ViolationAdapter;
import com.studyroom.app.util.ApiTasks;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;

/** 违规记录页：账单式扣分/加分记录与规则说明。 */
public class ViolationsActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_violations);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        ((TextView) findViewById(R.id.tvViolationsTitle)).setText(t("violations.title"));
        ((TextView) findViewById(R.id.tvCreditLabel)).setText(t("violations.creditScore"));
        ((TextView) findViewById(R.id.tvCountLabel)).setText(t("violations.totalCount"));
        ((TextView) findViewById(R.id.tvRulesTitle)).setText(t("violations.rulesTitle"));
        ((TextView) findViewById(R.id.tvRulesContent)).setText(t("violations.rulesContent"));
        ((TextView) findViewById(R.id.tvViolationTipTitle)).setText(t("violations.banTipTitle"));
        ((TextView) findViewById(R.id.tvSectionDeductions)).setText(t("violations.sectionDeductions"));
        ((TextView) findViewById(R.id.tvSectionBonuses)).setText(t("violations.sectionBonuses"));
        ((TextView) findViewById(R.id.tvBonusEmpty)).setText(t("violations.bonusEmpty"));

        ProgressBar bar = findViewById(R.id.progressViolations);
        bar.setMax(3);
        loadViolations();
    }

    private void loadViolations() {
        View emptyState = findViewById(R.id.emptyState);
        LinearLayout violationsContainer = findViewById(R.id.violationsContainer);
        LinearLayout bonusContainer = findViewById(R.id.bonusContainer);
        ProgressBar bar = findViewById(R.id.progressViolations);
        int max = 3;

        ApiTasks.run(this, () -> {
            String token = ApiTasks.token();
            JSONObject profile = UserApi.fetchProfile(token);
            List<Violation> violations = ViolationApi.listViolations(token);
            return new Object[]{profile, violations};
        }, new ApiTasks.Callback<Object[]>() {
            @Override
            public void onSuccess(Object[] data) {
                JSONObject profile = (JSONObject) data[0];
                @SuppressWarnings("unchecked")
                List<Violation> violations = (List<Violation>) data[1];
                int count = profile.optInt("violationCount", violations.size());
                int credit = profile.optInt("creditScore", 100);
                boolean bookingBanned = profile.optBoolean("bookingBanned", false);
                String banUntil = profile.optString("bookingBannedUntil", "");

                ((TextView) findViewById(R.id.tvCreditScore)).setText(String.valueOf(credit));
                ((TextView) findViewById(R.id.tvViolationCount)).setText(count + "/" + max);
                bar.setProgress(Math.min(count, max));
                bindBanStatus(bookingBanned, banUntil);
                bindViolationList(violations, violationsContainer, emptyState);
                bindBonusList(profile.optJSONArray("creditBonuses"), bonusContainer);
            }

            @Override
            public void onError(String message) {
                ((TextView) findViewById(R.id.tvCreditScore)).setText("100");
                ((TextView) findViewById(R.id.tvViolationCount)).setText("0/" + max);
                bar.setProgress(0);
                violationsContainer.removeAllViews();
                bonusContainer.removeAllViews();
                emptyState.setVisibility(View.VISIBLE);
                findViewById(R.id.banStatusBox).setVisibility(View.GONE);
                findViewById(R.id.tvBonusEmpty).setVisibility(View.VISIBLE);
            }
        });
    }

    /** 仅在禁约期内展示提示。 */
    private void bindBanStatus(boolean bookingBanned, String banUntil) {
        View banBox = findViewById(R.id.banStatusBox);
        TextView tvTip = findViewById(R.id.tvViolationTip);
        if (bookingBanned && banUntil != null && !banUntil.isEmpty()) {
            banBox.setVisibility(View.VISIBLE);
            tvTip.setText(String.format(java.util.Locale.US, t("violations.banActive"), banUntil));
            return;
        }
        banBox.setVisibility(View.GONE);
    }

    private void bindViolationList(List<Violation> violations, LinearLayout container, View emptyState) {
        container.removeAllViews();
        if (violations.isEmpty()) {
            emptyState.setVisibility(View.VISIBLE);
            ((TextView) findViewById(R.id.tvEmptyTitle)).setText(t("violations.empty"));
            ((TextView) findViewById(R.id.tvEmptyMessage)).setText(t("violations.emptyTip"));
            return;
        }
        emptyState.setVisibility(View.GONE);
        LayoutInflater inflater = LayoutInflater.from(this);
        for (Violation violation : violations) {
            View item = inflater.inflate(R.layout.item_violation, container, false);
            ViolationAdapter.bindItem(item, violation);
            container.addView(item);
        }
    }

    private void bindBonusList(JSONArray bonuses, LinearLayout container) {
        container.removeAllViews();
        TextView tvEmpty = findViewById(R.id.tvBonusEmpty);
        if (bonuses == null || bonuses.length() == 0) {
            tvEmpty.setVisibility(View.VISIBLE);
            return;
        }
        tvEmpty.setVisibility(View.GONE);
        for (int i = 0; i < bonuses.length(); i++) {
            JSONObject bonus = bonuses.optJSONObject(i);
            if (bonus == null) {
                continue;
            }
            String type = bonus.optString("type", "");
            String title = "clean_streak".equals(type)
                    ? t("violations.bonusCleanTitle")
                    : t("violations.bonusConsecutiveTitle");
            String description = "clean_streak".equals(type)
                    ? t("violations.bonusCleanDescShort")
                    : t("violations.bonusConsecutiveDescShort");
            String dateTime = bonus.optString("date", "") + " " + bonus.optString("time", "");
            addBonusCard(title, description, dateTime.trim(), "+" + bonus.optInt("points", 0), container);
        }
    }

    private void addBonusCard(String title, String description, String dateTime, String points,
                              LinearLayout container) {
        View item = LayoutInflater.from(this).inflate(R.layout.item_credit_bonus, container, false);
        TextView tvTitle = item.findViewById(R.id.tvBonusTitle);
        TextView tvStatus = item.findViewById(R.id.tvBonusStatus);
        TextView tvDescription = item.findViewById(R.id.tvBonusDescription);
        TextView tvDetail = item.findViewById(R.id.tvBonusDetail);
        TextView tvPoints = item.findViewById(R.id.tvBonusPoints);
        tvTitle.setText(title);
        tvDescription.setText(description);
        tvDetail.setText(dateTime);
        tvPoints.setText(points);
        tvStatus.setText(t("violations.bonusEarned"));
        tvStatus.setBackgroundResource(R.drawable.bg_status_pill_green);
        tvStatus.setTextColor(getColor(R.color.green_600));
        container.addView(item);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadViolations();
    }
}
