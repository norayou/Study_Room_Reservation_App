package com.studyroom.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.studyroom.app.R;
import com.studyroom.app.api.ApiException;
import com.studyroom.app.api.AuthApi;
import com.studyroom.app.api.AuthResult;
import com.studyroom.app.util.DataSync;
import com.studyroom.app.util.PrefsHelper;

/**
 * 注册页：校验昵称/账号/密码后调用注册接口，成功后自动登录并进入主页。
 */
public class RegisterActivity extends BaseActivity {
    private static final String TAG = "RegisterActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        bindTexts();
        findViewById(R.id.tvBack).setOnClickListener(v -> finish());
        findViewById(R.id.tvLoginLink).setOnClickListener(v -> finish());
        EditText etDisplayName = findViewById(R.id.etDisplayName);
        EditText etAccount = findViewById(R.id.etAccount);
        EditText etPassword = findViewById(R.id.etPassword);
        EditText etConfirm = findViewById(R.id.etConfirm);
        TextView tvError = findViewById(R.id.tvError);
        Button btnRegister = findViewById(R.id.btnRegister);
        btnRegister.setOnClickListener(v -> {
            String displayName = etDisplayName.getText().toString().trim();
            String account = etAccount.getText().toString().trim();
            String password = etPassword.getText().toString();
            String confirm = etConfirm.getText().toString();
            StringBuilder err = new StringBuilder();
            // 纯数字账号按手机号规则，否则按学号长度校验
            if (displayName.length() < 2) {
                err.append(t("register.nameShort")).append("\n");
            }
            if (account.matches("\\d+")) {
                if (!account.matches("1\\d{10}")) {
                    err.append(t("register.phoneInvalid")).append("\n");
                }
            } else if (account.length() < 6) {
                err.append(t("register.accountShort")).append("\n");
            }
            if (password.length() < 6) {
                err.append(t("register.passwordShort")).append("\n");
            }
            if (!password.equals(confirm)) {
                err.append(t("register.passwordMismatch"));
            }
            if (err.length() > 0) {
                tvError.setText(err.toString().trim());
                tvError.setVisibility(View.VISIBLE);
                return;
            }
            tvError.setVisibility(View.GONE);
            btnRegister.setEnabled(false);
            new Thread(() -> {
                try {
                    AuthResult result = AuthApi.register(account, password, displayName);
                    runOnUiThread(() -> onRegisterSuccess(result, account));
                } catch (ApiException e) {
                    runOnUiThread(() -> {
                        btnRegister.setEnabled(true);
                        tvError.setText(e.getMessage());
                        tvError.setVisibility(View.VISIBLE);
                    });
                } catch (Exception e) {
                    runOnUiThread(() -> {
                        btnRegister.setEnabled(true);
                        Toast.makeText(this, t("login.networkError"), Toast.LENGTH_LONG).show();
                    });
                }
            }).start();
        });
    }

    /** 注册成功：写入 Token、同步订单/收藏后进入主页。 */
    private void onRegisterSuccess(AuthResult result, String account) {
        PrefsHelper prefs = new PrefsHelper(this);
        prefs.setToken(result.token);
        prefs.saveUserProfile(result.userId, result.account, result.displayName);
        prefs.setAccount(account);
        Toast.makeText(this, t("register.success"), Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            try {
                DataSync.syncAll(result.token);
            } catch (Exception e) {
                Log.w(TAG, "Post-register data sync failed", e);
            }
            runOnUiThread(() -> {
                startActivity(new Intent(this, MainActivity.class));
                finish();
            });
        }).start();
    }

    @Override
    protected void onResume() {
        super.onResume();
        bindTexts();
    }

    /** 绑定注册页所有标签、占位 hint 与按钮文案。 */
    private void bindTexts() {
        ((TextView) findViewById(R.id.tvBack)).setText(t("register.backToLogin"));
        ((TextView) findViewById(R.id.tvRegisterTitle)).setText(t("register.title"));
        ((TextView) findViewById(R.id.tvRegisterSubtitle)).setText(t("register.subtitle"));
        ((TextView) findViewById(R.id.tvDisplayNameLabel)).setText(t("register.displayName"));
        ((EditText) findViewById(R.id.etDisplayName)).setHint(t("register.displayNameHint"));
        ((TextView) findViewById(R.id.tvAccountLabelReg)).setText(t("register.account"));
        ((EditText) findViewById(R.id.etAccount)).setHint(t("register.accountHint"));
        ((TextView) findViewById(R.id.tvPasswordLabel)).setText(t("register.password"));
        ((EditText) findViewById(R.id.etPassword)).setHint(t("register.passwordHint"));
        ((TextView) findViewById(R.id.tvConfirmLabel)).setText(t("register.confirmPassword"));
        ((EditText) findViewById(R.id.etConfirm)).setHint(t("register.confirmHint"));
        ((Button) findViewById(R.id.btnRegister)).setText(t("register.button"));
        ((TextView) findViewById(R.id.tvLoginLink)).setText(t("register.login"));
    }
}
