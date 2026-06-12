package com.studyroom.app.ui;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.TextView;

import com.studyroom.app.R;
import com.studyroom.app.api.UserApi;
import com.studyroom.app.util.ApiTasks;
import com.studyroom.app.util.InteractionEffects;

/** 修改登录密码，成功后弹出提示并返回上一页。 */
public class ChangePasswordActivity extends BaseActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_change_password);

        ((TextView) findViewById(R.id.tvChangePwdTitle)).setText(t("changePassword.title"));
        ((TextView) findViewById(R.id.tvOldLabel)).setText(t("changePassword.old"));
        ((TextView) findViewById(R.id.tvNewLabel)).setText(t("changePassword.new"));
        ((TextView) findViewById(R.id.tvConfirmLabel)).setText(t("changePassword.confirm"));
        ((TextView) findViewById(R.id.tvTipsTitle)).setText(t("changePassword.tipsTitle"));
        ((TextView) findViewById(R.id.tvTip1)).setText(t("changePassword.tip1"));
        ((TextView) findViewById(R.id.tvTip2)).setText(t("changePassword.tip2"));
        ((TextView) findViewById(R.id.tvTip3)).setText(t("changePassword.tip3"));

        EditText etOld = findViewById(R.id.etOld);
        EditText etNew = findViewById(R.id.etNew);
        EditText etConfirm = findViewById(R.id.etConfirm);
        etOld.setHint(t("changePassword.oldHint"));
        etNew.setHint(t("changePassword.newHint"));
        etConfirm.setHint(t("changePassword.confirmHint"));

        TextView tvOldError = findViewById(R.id.tvOldError);
        TextView tvNewError = findViewById(R.id.tvNewError);
        TextView tvConfirmError = findViewById(R.id.tvConfirmError);
        TextView btnCancel = findViewById(R.id.btnCancel);
        TextView btnSubmit = findViewById(R.id.btnSubmit);
        btnCancel.setText(t("app.cancel"));
        btnSubmit.setText(t("app.submit"));

        View btnBack = findViewById(R.id.btnBack);
        InteractionEffects.apply(btnBack);
        InteractionEffects.apply(btnCancel);
        InteractionEffects.apply(btnSubmit);
        btnBack.setOnClickListener(v -> finish());
        btnCancel.setOnClickListener(v -> finish());

        btnSubmit.setOnClickListener(v -> {
            tvOldError.setVisibility(View.GONE);
            tvNewError.setVisibility(View.GONE);
            tvConfirmError.setVisibility(View.GONE);

            boolean valid = true;
            if (etOld.getText().toString().isEmpty()) {
                tvOldError.setText(t("changePassword.oldRequired"));
                tvOldError.setVisibility(View.VISIBLE);
                valid = false;
            }
            if (etNew.getText().toString().length() < 6) {
                tvNewError.setText(t("changePassword.newShort"));
                tvNewError.setVisibility(View.VISIBLE);
                valid = false;
            }
            if (!etNew.getText().toString().equals(etConfirm.getText().toString())) {
                tvConfirmError.setText(t("changePassword.mismatch"));
                tvConfirmError.setVisibility(View.VISIBLE);
                valid = false;
            }
            if (valid) {
                btnSubmit.setEnabled(false);
                String oldPwd = etOld.getText().toString();
                String newPwd = etNew.getText().toString();
                ApiTasks.run(this, () -> {
                    UserApi.changePassword(ApiTasks.token(), oldPwd, newPwd);
                    return true;
                }, new ApiTasks.Callback<Boolean>() {
                    @Override
                    public void onSuccess(Boolean ignored) {
                        showSuccessDialog();
                    }

                    @Override
                    public void onError(String message) {
                        btnSubmit.setEnabled(true);
                        tvOldError.setText(message);
                        tvOldError.setVisibility(View.VISIBLE);
                    }
                });
            }
        });
    }

    /** 展示修改成功弹窗，约 2 秒后自动关闭并结束页面。 */
    private void showSuccessDialog() {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        View content = getLayoutInflater().inflate(R.layout.dialog_change_password_success, null);
        dialog.setContentView(content);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            dialog.getWindow().setDimAmount(0.5f);
            dialog.getWindow().setLayout(
                    (int) (320 * getResources().getDisplayMetrics().density),
                    ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        ((TextView) content.findViewById(R.id.tvSuccessTitle)).setText(t("changePassword.successTitle"));
        ((TextView) content.findViewById(R.id.tvSuccessMessage)).setText(t("changePassword.successMessage"));
        dialog.setCancelable(false);
        dialog.show();
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            dialog.dismiss();
            finish();
        }, 2000);
    }
}
